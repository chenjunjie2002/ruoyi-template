/** 使用临时源码和模拟 npm 检查 Jenkins 配置隔离，不启动编译器或网络。 */
import assert from 'node:assert/strict'
import {createHash} from 'node:crypto'
import {cpSync, existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, realpathSync, rmSync, writeFileSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {basename, dirname, join} from 'node:path'
import {test} from 'node:test'
import {build, settings} from '../../scripts/jenkins/frontend.mjs'

const repository = new URL('../../', import.meta.url)
const appId = 'wx0123456789abcdef'
const title = '后台 · 应用'
const sha = data => createHash('sha256').update(data).digest('hex')

/** 示例中留空真实域名与小程序标识，用公开测试值补齐。 */
function fixture(t, project = 'mini', target = 'test') {
  const base = realpathSync(tmpdir())
  const root = mkdtempSync(join(base, 'ruoyi-frontend-'))
  t.after(() => {
    assert.equal(dirname(realpathSync(root)), base)
    assert(basename(root).startsWith('ruoyi-frontend-'))
    rmSync(root, {recursive: true, force: true})
  })
  const file = join(root, 'managed.env')
  const template = new URL('scripts/jenkins/env-examples/' + project + '.' + target + '.env.example', repository)
  const text = readFileSync(template, 'utf8').replace('.example.invalid', '.example.org')
    .replace(/VITE_WEIXIN_APPID=.*/, 'VITE_WEIXIN_APPID=' + appId)
    .replace(/VITE_APP_TITLE=.*/, "VITE_APP_TITLE = '" + title + "'")
  writeFileSync(file, text)
  const prefix = project === 'mini' ? 'MINI' : 'PC'
  const env = {
    PATH: 'node-bin', TARGET: target, [prefix + '_ENV_FILE']: file, [prefix + '_ENV_SHA']: sha(text),
    VITE_APP_BASE_API: '/dev-api', VITE_APP_ENV: 'development', VITE_BUILD_COMPRESS: 'none', VITE_SECRET: 'sensitive',
    VITE_SITE_URL: 'https://wrong.example.org', VITE_PRIVACY_URL: 'http://localhost', VITE_AGREEMENT_URL: 'file:///tmp',
    NODE_OPTIONS: '--bad-flag', MINI_ENV: 'development', UNI_PLATFORM: 'unexpected', UNI_SCRIPT: 'unexpected',
    UNI_CUSTOM_SCRIPT: 'unexpected', UNI_INPUT_DIR: 'unexpected', npm_config_registry: 'unexpected',
    DEPLOY_CONFIG: 'private.json', KNOWN_HOSTS: 'private-hosts', REPO_KEY: 'private', JENKINS_URL: 'private'
  }
  return {root, file, text, env, source: join(root, project)}
}

/** 构造仅含构建所需静态配置的目录，仓库 .env 和上传脚本不应出现在临时构建工作目录。 */
function sourceFiles(root, project) {
  const source = join(root, project)
  for (const dir of ['src', 'public', 'vite', 'node_modules']) mkdirSync(join(source, dir), {recursive: true})
  mkdirSync(join(root, 'shared'))
  for (const name of ['tsconfig.json', 'package.json', 'vite.config.ts']) writeFileSync(join(source, name), '{}')
  for (const name of ['.env', '.env.local', '.env.test', '.env.production', '.env.staging', 'src/.env', 'upload-weixin.cjs']) {
    writeFileSync(join(source, name), 'not-for-build')
  }
  writeFileSync(join(root, 'shared/.env'), 'not-for-build')
  writeFileSync(join(source, 'index.html'), '<title>local</title>')
  if (project === 'mini') {
    for (const name of ['src/pages.json', 'src/manifest.json']) {
      cpSync(new URL('mini/' + name, repository), join(source, name))
    }
  }
}

for (const [project, target, mode, tasks] of [
  ['pc-web', 'test', 'staging', ['build:stage']],
  ['pc-web', 'prod', 'production', ['build:prod']],
  ['mini', 'test', 'test', ['build:h5:test', 'build:mp-weixin:test']],
  ['mini', 'prod', 'production', ['build:h5:prod', 'build:mp-weixin:prod']]
]) {
  test(project + ' ' + target + ' 只使用对应 Managed file 和发布模式', t => {
    const {root, file, text, env, source} = fixture(t, project, target)
    sourceFiles(root, project)
    const before = readFileSync(join(source, 'index.html'), 'utf8')
    const checked = settings(file, project, target, sha(text))
    assert.equal(checked.VITE_APP_TITLE, title)
    assert.equal(checked.VITE_APP_ENV, mode)
    assert.equal(checked.VITE_APP_BASE_API.endsWith(target === 'test' ? '/stage-api' : '/prod-api'), true)
    const calls = []
    const mobile = project === 'mini'
    build(project, env, root, (command, args, {cwd, env: node}) => {
      assert.equal(args.at(-2), 'run')
      const task = args.at(-1)
      calls.push(task)
      assert.notEqual(cwd, source)
      assert.equal(node.npm_config_offline, 'true')
      assert.equal(node.NODE_ENV, 'production')
      assert.equal(node.CI, 'true')
      assert.deepEqual(Object.fromEntries(Object.entries(node).filter(([key]) => key.startsWith('VITE_'))), checked)
      for (const key of Object.keys(env)) {
        if (key !== 'PATH' && !Object.hasOwn(checked, key)) assert.equal(node[key], undefined, key)
      }
      assert(!readdirSync(dirname(cwd), {recursive: true}).some(path => path.includes('.env') || path.includes('upload-weixin')))
      if (mobile) {
        assert.equal(node.VITE_SITE_URL, 'https://ruoyi.vip')
        assert.equal(node.VITE_PRIVACY_URL, 'https://ruoyi.vip/protocol.html')
        assert.equal(node.VITE_AGREEMENT_URL, 'https://ruoyi.vip/protocol.html')
        const manifest = JSON.parse(readFileSync(join(cwd, 'src/manifest.json'), 'utf8'))
        assert.equal(manifest['mp-weixin'].appid, appId)
        assert.equal(manifest.h5.title, title)
        assert.equal(manifest.name, title)
        const pages = readFileSync(join(cwd, 'src/pages.json'), 'utf8')
        assert(pages.includes('// #ifdef MP-WEIXIN'))
        assert.equal(pages.split(title).length, 3)
        assert.equal(readFileSync(join(cwd, 'index.html'), 'utf8'), '<title>' + title + '</title>')
      } else {
        assert.equal(node.VITE_BUILD_COMPRESS, 'gzip')
      }
      const out = mobile ? join(cwd, 'dist/build', target, task.split(':')[1]) : join(cwd, 'dist')
      mkdirSync(out, {recursive: true})
      writeFileSync(join(out, task.includes('mp-weixin') ? 'app.js' : 'index.html'), task)
    })
    assert.deepEqual(calls, tasks)
    assert.equal(readFileSync(join(source, 'index.html'), 'utf8'), before)
    assert.equal(readFileSync(join(source, '.env'), 'utf8'), 'not-for-build')
    assert.equal(readFileSync(file, 'utf8'), text)
    assert(!readdirSync(source).some(name => name.startsWith('.jenkins-')))
    if (mobile) {
      assert(existsSync(join(source, 'dist/build', target, 'h5/index.html')))
      assert(existsSync(join(source, 'dist/build', target, 'mp-weixin/app.js')))
      assert.deepEqual(readFileSync(join(source, 'src/manifest.json')), readFileSync(new URL('mini/src/manifest.json', repository)))
    } else assert(existsSync(join(source, 'dist/index.html')))
  })
}

test('白名单拒绝重复、缺失、跨项目和敏感键，错误信息不回显配置', t => {
  const {file, text} = fixture(t)
  for (const tampered of [
    text + '\nVITE_APP_TITLE=hidden', text + '\nVITE_BUILD_COMPRESS=gzip',
    text + '\nTOKEN=hidden', text + '\nVITE_SECRET=hidden', text + '\nexport VITE_KEY=hidden',
    text.replace(/VITE_APP_TITLE\s*=.*/, ''), text.replace(/VITE_WEIXIN_APPID=.*/, ''),
    text.replace(appId, 'hidden'), text.replace(title, '</title>hidden'), text.replace(title, '$' + '{hidden}')
  ]) {
    writeFileSync(file, tampered)
    assert.throws(() => settings(file, 'mini', 'test'), error => !error.message.includes('hidden'))
  }
})

test('拒绝跨环境、占位域名、凭据、非 HTTPS、路径注入及错误模式', t => {
  const {file, text} = fixture(t)
  for (const url of [
    'http://api.example.org/stage-api', 'https://user:pass@api.example.org/stage-api',
    'https://api.example.invalid/stage-api', 'https://api.localhost/stage-api', 'https://api..org/stage-api',
    'https://api.example.org/prod-api', 'https://api.example.org/stage-api?x=y',
    'https://api.example.org/a/../stage-api', '/stage-api'
  ]) {
    writeFileSync(file, text.replace(/VITE_APP_BASE_API=.*/, 'VITE_APP_BASE_API=' + url))
    assert.throws(() => settings(file, 'mini', 'test'), /HTTPS API/)
  }
  writeFileSync(file, text)
  assert.throws(() => settings(file, 'mini', 'prod'), /VITE_APP_ENV/)
  assert.throws(() => settings(file, 'mini', 'dev'))
  assert.throws(() => settings(file, 'other', 'test'))
})

test('官网、隐私和协议地址独立必填，保留查询参数与片段，拒绝脚本、凭据与本地地址', t => {
  const {file, text} = fixture(t)
  const urls = {
    VITE_SITE_URL: 'https://site.example.org',
    VITE_PRIVACY_URL: 'https://policy.example.org/privacy?language=zh-CN&version=1',
    VITE_AGREEMENT_URL: 'https://policy.example.org/legal#agreement'
  }
  let valid = text
  for (const [key, value] of Object.entries(urls)) {
    valid = valid.replace(new RegExp(key + '=.*'), key + '=' + value)
  }
  writeFileSync(file, valid)
  const checked = settings(file, 'mini', 'test')
  for (const [key, value] of Object.entries(urls)) {
    assert.equal(checked[key], value)
    writeFileSync(file, valid.replace(key + '=' + value, ''))
    assert.throws(() => settings(file, 'mini', 'test'), new RegExp(key))
    for (const invalid of ['javascript:alert(1)', 'data:text/html,hidden', 'http://example.org', '//example.org',
      'https://hidden:pass@example.org', 'https://@example.org', 'https://127.0.0.1', 'https://site.localhost',
      'https://example.invalid', 'https://example.org/a b', 'https://example.org/?access_token=hidden']) {
      writeFileSync(file, valid.replace(value, invalid))
      assert.throws(() => settings(file, 'mini', 'test'),
        error => error.message.includes(key) && !error.message.includes('hidden'))
    }
  }
})

test('支持 UTF-8 BOM、CRLF 和明确的压缩选项，PC 只能使用本环境相对路径', t => {
  const {file, text} = fixture(t, 'pc-web')
  for (const value of ['none', 'gzip', 'brotli', 'gzip,brotli', 'brotli,gzip']) {
    const raw = '\ufeff' + text.replace('gzip', value).replace(/\r?\n/g, '\r\n')
    writeFileSync(file, raw)
    assert.equal(settings(file, 'pc-web', 'test', sha(raw)).VITE_BUILD_COMPRESS, value)
  }
  for (const bad of [text.replace('gzip', 'unknown'), text.replace('/stage-api', '/prod-api'),
    text.replace('/stage-api', 'https://api.example.org/stage-api')]) {
    writeFileSync(file, bad)
    assert.throws(() => settings(file, 'pc-web', 'test'))
  }
})

test('预检摘要缺失或文件在预检后变更时禁止执行构建', t => {
  const {root, file, text, env} = fixture(t)
  writeFileSync(file, text + '\n# changed')
  assert.throws(() => build('mini', env, root), /已变更/)
  delete env.MINI_ENV_SHA
  assert.throws(() => build('mini', env, root), /SHA256/)
})

test('第二个平台失败时不发布部分产物，既有产物不覆盖', t => {
  const {root, source, env} = fixture(t)
  sourceFiles(root, 'mini')
  assert.throws(() => build('mini', env, root, (_, args, {cwd}) => {
    if (args.at(-1) === 'build:mp-weixin:test') throw new Error('模拟编译失败')
    mkdirSync(join(cwd, 'dist/build/test/h5'), {recursive: true})
    writeFileSync(join(cwd, 'dist/build/test/h5/index.html'), 'partial')
  }), /模拟编译失败/)
  assert(!existsSync(join(source, 'dist')))
  assert(!readdirSync(source).some(name => name.startsWith('.jenkins-')))
  mkdirSync(join(source, 'dist/build/test'), {recursive: true})
  const saved = join(source, 'dist/build/test/old')
  writeFileSync(saved, 'original')
  assert.throws(() => build('mini', env, root), /已有构建产物/)
  assert.equal(readFileSync(saved, 'utf8'), 'original')
})
