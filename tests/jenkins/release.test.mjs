/** 临时配置与单命令 SSH 替身，验证 Jenkins 端的配置边界和归档规则。 */
import assert from 'node:assert/strict'
import {test} from 'node:test'
import {existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync} from 'node:fs'
import {join} from 'node:path'
import {tmpdir} from 'node:os'
import {buildPaths, deployConfig, managed} from '../../scripts/jenkins/config.mjs'
import {archive, checkFrontend, checkJar, checkMember, main, releaseTag, verify} from '../../scripts/jenkins/release.mjs'
import {ssh} from '../../scripts/jenkins/ssh.mjs'

const example = name => readFileSync(new URL('../../scripts/jenkins/env-examples/' + name + '.example', import.meta.url), 'utf8')
const api = 'https://mobile.example.org/stage-api'
const password = 'artificial-unit-password'
const tag = 'test-20261228-130000-1'
const config = JSON.parse(example('deploy.test.json'))
const javaBaseImage = JSON.parse(example('build.json')).javaBaseImage
const runtime = example('runtime.yml').replace(/REPLACE_[A-Z_]+/g, field => ({
  REPLACE_PROFILE: 'test', REPLACE_MYSQL_HOST: 'mysql.test.internal', REPLACE_MYSQL_DATABASE: 'unit',
  REPLACE_MYSQL_USER: 'unituser', REPLACE_PUBLIC_API: api, REPLACE_REDIS_HOST: 'redis.test.internal',
  REPLACE_HOLIDAY_URL: 'https://calendar.example.org/data', REPLACE_TOKEN_SECRET: 'z'.repeat(48)
})[field] || password)

function fixture(t) {
  const root = mkdtempSync(join(tmpdir(), 'ruoyi-ut-'))
  t.after(() => rmSync(root, {recursive: true, force: true}))
  const env = {TARGET: 'test', BRANCH_NAME: 'test', RELEASE_TAG: tag, REVISION: 'c'.repeat(40),
    ARCHIVE_ROOT: join(root, 'archives'), MOBILE_API: api, PC_API: '/stage-api'}
  const files = {
    BUILD_CONFIG: JSON.stringify({javaBaseImage, mavenRepository: join(root, 'maven'), archiveRoot: env.ARCHIVE_ROOT}),
    KNOWN_HOSTS: 'test.example.org unit-test-host-key', DEPLOY_CONFIG: JSON.stringify(config),
    PC_ENV_FILE: example('pc-web.test.env'),
    MINI_ENV_FILE: example('mini.test.env').replace(/VITE_APP_BASE_API=.*/, 'VITE_APP_BASE_API=' + api)
      .replace(/VITE_WEIXIN_APPID=.*/, 'VITE_WEIXIN_APPID=wx0123456789abcdef'),
    RUNTIME_FILE: runtime
  }
  for (const [key, data] of Object.entries(files)) {
    env[key] = join(root, key)
    writeFileSync(env[key], data)
  }
  env.CONFIG_SHA = managed(env).summary.digest
  return {root, env, dir: join(env.ARCHIVE_ROOT, 'test', tag)}
}

test('Managed files 是唯一配置来源，预检只回传公开变量和摘要', t => {
  const {env} = fixture(t)
  const result = main('config', env)
  const summary = JSON.parse(result)
  assert.equal(summary.api, api)
  assert.equal(summary.pcApi, env.PC_API)
  assert.equal(summary.archiveRoot, env.ARCHIVE_ROOT)
  assert.equal(summary.webRoot, config.webRoot)
  assert.equal(summary.h5Root, config.h5Root)
  assert.match(summary.digest, /^[a-f0-9]{64}$/)
  for (const privateValue of [password, 'mysql.test.internal', 'redis.test.internal', 'z'.repeat(48)]) {
    assert(!result.includes(privateValue))
  }
  const loaded = managed(env, summary.digest)
  assert.equal(loaded.runtime.toString(), runtime)
  assert.equal(summary.javaBaseImage, javaBaseImage)
  assert.deepEqual(Object.keys(loaded).sort(), ['config', 'runtime', 'summary'])
})

test('每一份受管文件丢失或在确认期间变更均中止', t => {
  const {env} = fixture(t)
  const {digest} = managed(env).summary
  for (const key of ['BUILD_CONFIG', 'KNOWN_HOSTS', 'DEPLOY_CONFIG', 'PC_ENV_FILE', 'MINI_ENV_FILE', 'RUNTIME_FILE']) {
    const before = readFileSync(env[key])
    assert.throws(() => managed({...env, [key]: ''}), /未绑定/)
    writeFileSync(env[key], 'changed')
    assert.throws(() => managed(env, digest), /变更/)
    writeFileSync(env[key], before)
  }
})

test('后端配置和移动 API 必须一致，基础镜像由共用构建配置提供', t => {
  const {env} = fixture(t)
  writeFileSync(env.RUNTIME_FILE, runtime.replace(api, 'https://other.example.org/stage-api'))
  assert.throws(() => managed(env), /移动 API/)
  writeFileSync(env.RUNTIME_FILE, runtime)
  const build = JSON.parse(readFileSync(env.BUILD_CONFIG))
  for (const bad of ['', '-version', 'bad image']) assert.throws(() => buildPaths({...build, javaBaseImage: bad}), /基础镜像/)
})

test('拒绝跨环境、错误主机和互相嵌套的发布、站点或宿主机目录', () => {
  assert.equal(deployConfig(config, 'test'), config)
  for (const bad of [{target: 'prod'}, {api}, {host: '-other'}, {user: 'me@host'}, {httpPort: 0},
    {port: 70000}, {h5Root: ''}, {root: '/tmp/../srv'}, {h5Root: config.webRoot},
    {webRoot: '/srv/ruoyi/sub'}, {uploadRoot: config.logRoot}, {logRoot: config.h5Root + '/logs'}]) {
    assert.throws(() => deployConfig({...config, ...bad}, 'test'))
  }
  assert.throws(() => buildPaths({javaBaseImage, mavenRepository: tmpdir(), archiveRoot: join(tmpdir(), 'other')}))
})

test('只允许 test 与 master 对应的发布标签', () => {
  for (const bad of [{BRANCH_NAME: 'master'}, {TARGET: 'prod'}, {RELEASE_TAG: '../' + tag}, {RELEASE_TAG: 'prod-20261228-130000-1'}]) {
    assert.throws(() => main('config', {TARGET: 'test', BRANCH_NAME: 'test', RELEASE_TAG: tag, ...bad}), /分支|标签/)
  }
})

test('拒绝内嵌 Spring 运行配置的 JAR', () => {
  const entry = 'BOOT-INF/classes/com/ruoyi/RuoYiApplication.class'
  checkJar('jar', () => entry)
  for (const file of ['application.yml', 'application-test.yaml', 'config/application-prod.properties', 'bootstrap.yml']) {
    assert.throws(() => checkJar('jar', () => entry + '\nBOOT-INF/classes/' + file), /Spring/)
  }
  assert.throws(() => checkJar('jar', () => ''), /Java/)
})

test('新构建和历史包不能包含脚本、配置、路径越界或非站点内容', () => {
  for (const path of ['deploy.sh', 'web/backup.sh.gz', 'h5/config.sh', 'private/runtime.yml',
    'web/../nested.js', 'h5/.env', 'private/ruoyi-admin.jar', 'web/ops.ps1', 'web//file.js', '/index.html']) {
    assert.throws(() => checkMember(path, false))
  }
  for (const path of ['web/index.html', 'h5/app.js.gz', 'h5/assets/icon.woff2', 'private/compose.yaml', 'private/backend.tar']) {
    checkMember(path, false)
  }
})

function saveImage(jar, output, env, settings) {
  assert.equal(settings.runtime.toString(), runtime)
  assert.equal(env.RELEASE_TAG, tag)
  writeFileSync(output, 'mock-image')
  return 'sha256:' + 'f'.repeat(64)
}

function artifacts(t) {
  const {root, dir, env} = fixture(t)
  for (const [name, address] of [['pc-web/dist', env.PC_API], ['mini/dist/build/test/h5', api],
    ['mini/dist/build/test/mp-weixin', api]]) {
    const target = join(root, name)
    mkdirSync(target, {recursive: true})
    writeFileSync(join(target, 'app.js'), address)
    writeFileSync(join(target, 'app.json'), '{}')
    writeFileSync(join(target, 'index.html'), 'entry')
    writeFileSync(join(target, 'version.json'), '{"version":"unit"}')
  }
  mkdirSync(join(root, 'server/ruoyi-admin/target'), {recursive: true})
  writeFileSync(join(root, 'server/ruoyi-admin/target/ruoyi-admin.jar'), 'mock-jar')
  return {root, dir, env}
}

test('仅成功、同环境且摘要一致的版本可回滚，小程序单独归档', t => {
  const {root, dir, env} = artifacts(t)
  archive(dir, env, root, () => {}, saveImage)
  assert(existsSync(join(root, 'mp-weixin.tar.gz')))
  const manifest = verify(dir, env)
  assert.equal(manifest.revision, env.REVISION)
  assert.equal(manifest.imageId, 'sha256:' + 'f'.repeat(64))
  assert.throws(() => main('deploy', env), /SSH Agent/)
  const rollback = {...env, SOURCE_TAG: tag}
  assert.throws(() => verify(dir, rollback), /成功/)
  main('record', env)
  assert.equal(main('verify', rollback), env.REVISION)
  for (const key of ['PC_API', 'MOBILE_API', 'REVISION', 'SOURCE_TAG']) {
    assert.throws(() => verify(dir, {...rollback, [key]: 'wrong'}))
  }
  writeFileSync(join(dir, 'release.tar.gz'), 'bad')
  assert.throws(() => verify(dir, rollback), /SHA256/)
})

test('拒绝开发 API 与误入公开目录的脚本', t => {
  const {root, dir, env} = artifacts(t)
  const web = join(root, 'pc-web/dist')
  writeFileSync(join(web, 'bad.js'), '/dev-api')
  assert.throws(() => checkFrontend(web, env.PC_API), /开发/)
  writeFileSync(join(web, 'bad.js'), 'ok')
  writeFileSync(join(web, 'bad.sh'), 'forbidden')
  assert.throws(() => archive(dir, env, root, () => {}, saveImage), /站点/)
})

test('远端只调用系统命令，SSH 使用 Agent，禁止单传 YAML 和脚本', () => {
  const calls = []
  const remote = ssh(config, '/agent/known hosts', (name, args, options) => {
    calls.push({name, args, options})
    return {stdout: 'ok\n', status: 0}
  })
  try {
    const path = config.root + '/test/.jenkins/123/release.tar.gz'
    remote.put(path, Buffer.from('image-bundle'))
    assert.throws(() => remote.put(config.root + '/test/runtime.yml', Buffer.from(runtime)), /未授权/)
    assert.equal(remote.run(['docker', 'inspect', '--format', '{{index .Config.Labels "project"}}', 'id']), 'ok')
    for (const {name, args} of calls) {
      assert.equal(name, 'ssh')
      assert.equal(args.at(-2), config.user + '@' + config.host)
      assert(args.includes('StrictHostKeyChecking=yes'))
      assert(args.includes('IdentityFile=none'))
      assert(!args.includes('-i'))
      assert(!args.join(' ').includes(password))
      assert(!/bash|\.sh\b|[\r\n]/.test(args.at(-1)))
    }
    assert.match(calls[0].args.at(-1), /'install' '-m' '0600'/)
    assert.match(calls[1].args.at(-1), /^'dd'/)
    assert.equal(calls[1].options.input.toString(), 'image-bundle')
    assert.throws(() => remote.put(path + '.sh', Buffer.from('no')))
    assert.throws(() => remote.run(['sh', '-c', 'true']))
    assert.throws(() => remote.run(['sudo', '-n', 'sh', '-c', 'true']))
    assert.throws(() => remote.run(['cat', 'bad\ninput']))
  } finally { remote.close() }
})

test('历史回滚验证注释标签剥离后的提交，发布只推本次构建标签', () => {
  const env = {TARGET: 'test', RELEASE_TAG: tag, SOURCE_TAG: tag, REVISION: 'b'.repeat(40),
    REPO_URL: 'https://git.example.org/project', BUILD_NUMBER: '1'}
  const calls = []
  const git = (name, args) => {
    assert.equal(name, 'git')
    calls.push(args)
    if (args[0] === 'ls-remote') return env.REVISION + '\trefs/tags/' + tag + '^{}\n'
    if (args[0] === 'rev-parse') return env.REVISION
    return ''
  }
  releaseTag('verify-tag', env, git)
  assert.throws(() => releaseTag('verify-tag', env, () => 'wrong'))
  assert.throws(() => releaseTag('push-tag', env, git))
  assert.equal(calls.length, 1)
  releaseTag('push-tag', {...env, SOURCE_TAG: ''}, git)
  assert.deepEqual(calls.at(-1), ['push', env.REPO_URL, 'refs/tags/' + tag + ':refs/tags/' + tag])
})

test('SSH 只将 test 的状态 1 视为不存在，断线不泄露输出', () => {
  let status = 1
  const remote = ssh(config, '/hosts', () => ({status, stdout: password, stderr: password}))
  try {
    assert.equal(remote.test(['test', '-e', '/foo']), false)
    status = 255
    assert.throws(() => remote.test(['test', '-e', '/foo']), error =>
      error.code === 255 && !error.message.includes(password))
  } finally { remote.close() }
})

test('CI 只运行单测，部署逻辑在 Jenkins 的 JS 工具中执行', () => {
  const pipeline = readFileSync(new URL('../../Jenkinsfile', import.meta.url), 'utf8')
  assert.match(pipeline, /configFileProvider/)
  assert.match(pipeline, /nodejs 'node'/)
  assert.match(pipeline, /dockerTool 'docker'/)
  assert.match(pipeline, /sshagent\(credentials: \["ruoyi-\$\{env.TARGET\}-ssh"\]\) \{[^}]*release\.mjs deploy/)
  assert.doesNotMatch(pipeline, /sudo|nginx|sshUserPrivateKey|node-install/i)
  assert.match(pipeline, /node scripts\/jenkins\/release.mjs deploy/)
  assert.match(pipeline, /npm run test:unit/)
  assert.doesNotMatch(pipeline, /playwright|selenium|deploy-cos|upload:mp-weixin|bash -s|python|\.sh\b/)
})
