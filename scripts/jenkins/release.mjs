/** Jenkins 私有归档包含已打入受管 YAML 的应用镜像。小程序包独立归档。 */
import {execFileSync} from 'node:child_process'
import {createHash, randomBytes} from 'node:crypto'
import {chmodSync, closeSync, cpSync, existsSync, mkdirSync, mkdtempSync, openSync, readFileSync, readSync,
  readdirSync, rmSync, statSync, writeFileSync} from 'node:fs'
import {isAbsolute, join, posix, resolve, sep} from 'node:path'
import {create, list} from 'tar'
import {managed} from './config.mjs'
import {deploy} from './deploy.mjs'
import {buildImage} from './image.mjs'
import {ssh} from './ssh.mjs'

const composeFile = join(import.meta.dirname, 'compose.yaml')
const privateFiles = ['private/compose.yaml', 'private/backend.tar']
const staticTypes = /\.(?:html|css|scss|m?js|json|txt|webmanifest|wasm|ico|png|webp|jpe?g|gif|svg|avif|woff2?|ttf|otf)(?:\.gz|\.br)?$/i

function check(value, reason) {
  if (!value) throw new Error(reason)
}

export function digest(file) {
  const hash = createHash('sha256')
  const fd = openSync(file, 'r')
  const buffer = Buffer.alloc(1024 * 1024)
  try {
    for (let n; (n = readSync(fd, buffer)) > 0;) hash.update(buffer.subarray(0, n))
  } finally {
    closeSync(fd)
  }
  return hash.digest('hex')
}

export function checkJar(file, run = execFileSync) {
  const entries = run('jar', ['--list', '--file', file], {encoding: 'utf8', maxBuffer: 16 * 1024 * 1024}).split(/\r?\n/)
  check(entries.includes('BOOT-INF/classes/com/ruoyi/RuoYiApplication.class'), '缺少可执行 Java 入口')
  check(!entries.some(name => /^BOOT-INF\/classes\/(?:.*\/)?(?:application|bootstrap)(?:-.*)?\.(?:ya?ml|properties)$/i.test(name)),
    'JAR 禁止内置 Spring 运行配置')
}

export function checkFrontend(dir, api, mini = false) {
  if (mini) {
    for (const name of ['app.js', 'app.json']) check(statSync(join(dir, name)).size, '缺少小程序入口')
  } else {
    check(statSync(join(dir, 'index.html')).size && JSON.parse(readFileSync(join(dir, 'version.json'))).version, '站点产物不完整')
  }
  let found = false
  for (const path of readdirSync(dir, {recursive: true})) {
    if (!path.endsWith('.js')) continue
    const data = readFileSync(join(dir, path))
    check(!data.includes('.example.invalid/') && !data.includes('/dev-api'), '前端产物含开发地址或占位域名')
    if (data.includes(api)) found = true
  }
  check(found, '前端产物没有包含受管 API 地址')
}

export function checkMember(path, directory) {
  check(!/[\\\x00-\x1f\x7f]/.test(path) && path.split('/').every(part => part && part !== '.' && part !== '..'),
    '发布包路径无效')
  if (path.split('/')[0] === 'private') {
    check(directory ? path === 'private' : privateFiles.includes(path), '私有目录只允许应用镜像和 Compose')
  } else {
    check(/^(web|h5)(\/|$)/.test(path) && (directory || staticTypes.test(posix.basename(path))), '禁止发布非站点文件')
  }
}

export function verifyBundle(bundle) {
  const required = new Set([...privateFiles, 'web/index.html', 'web/version.json', 'h5/index.html', 'h5/version.json'])
  const seen = new Set()
  const template = createHash('sha256')
  list({file: bundle, sync: true, strict: true, onReadEntry(entry) {
    const directory = entry.type === 'Directory'
    check(directory || entry.type === 'File', '发布包禁止链接或特殊文件')
    const path = directory ? entry.path.replace(/\/$/, '') : entry.path
    checkMember(path, directory)
    check(!seen.has(path), '归档文件重复')
    seen.add(path)
    if (required.delete(path)) check(!directory && entry.size > 0, '发布包入口或私有文件无效')
    if (path === 'private/compose.yaml') entry.on('data', chunk => template.update(chunk))
  }})
  check(required.size === 0, '发布包内容不完整')
  check(template.digest('hex') === digest(composeFile), 'Compose 模板已变化，需先核验历史版本')
}

export function archive(dir, env, root = process.cwd(), inspectJar = checkJar, makeImage = buildImage) {
  check(env.CONFIG_SHA, '缺少配置预检摘要')
  const settings = managed(env, env.CONFIG_SHA)
  check(settings.summary.archiveRoot === env.ARCHIVE_ROOT, '归档目录不一致')
  const mobile = join(root, 'mini/dist/build', env.TARGET)
  const web = join(root, 'pc-web/dist')
  const jar = join(root, 'server/ruoyi-admin/target/ruoyi-admin.jar')
  inspectJar(jar)
  checkFrontend(web, env.PC_API)
  checkFrontend(join(mobile, 'h5'), env.MOBILE_API)
  checkFrontend(join(mobile, 'mp-weixin'), env.MOBILE_API, true)
  mkdirSync(join(dir, '..'), {recursive: true, mode: 0o700})
  mkdirSync(dir, {mode: 0o700})
  create({sync: true, gzip: true, cwd: mobile, file: join(root, 'mp-weixin.tar.gz')}, ['mp-weixin'])
  const bundle = join(dir, 'release.tar.gz')
  const work = mkdtempSync(join(dir, 'package-'))
  let imageId
  try {
    mkdirSync(join(work, 'private'), {mode: 0o700})
    imageId = makeImage(jar, join(work, 'private/backend.tar'), env, settings)
    cpSync(web, join(work, 'web'), {recursive: true})
    cpSync(join(mobile, 'h5'), join(work, 'h5'), {recursive: true})
    cpSync(composeFile, join(work, 'private/compose.yaml'))
    create({sync: true, strict: true, gzip: {level: 2}, cwd: work, file: bundle, filter(path, stat) {
      check(stat.isFile() || stat.isDirectory(), '构建产物不能含链接')
      checkMember(path.replace(/\/$/, ''), stat.isDirectory())
      return true
    }}, ['web', 'h5', 'private'])
    chmodSync(bundle, 0o600)
  } finally {
    rmSync(work, {recursive: true, force: true})
  }
  const manifest = {tag: env.RELEASE_TAG, revision: env.REVISION, imageId,
    api: env.MOBILE_API, pcApi: env.PC_API, sha256: digest(bundle)}
  writeFileSync(join(dir, 'manifest.json'), JSON.stringify(manifest), {flag: 'wx'})
}

export function verify(dir, env) {
  const manifest = JSON.parse(readFileSync(join(dir, 'manifest.json')))
  check(manifest.tag === env.RELEASE_TAG && manifest.api === env.MOBILE_API && manifest.pcApi === env.PC_API,
    '版本或 API 不一致')
  check(/^[0-9a-f]{40}$/.test(manifest.revision) && (!env.REVISION || manifest.revision === env.REVISION), '归档提交不匹配')
  check(/^sha256:[0-9a-f]{64}$/.test(manifest.imageId), '归档镜像 ID 无效')
  if (env.SOURCE_TAG) {
    check(env.SOURCE_TAG === manifest.tag && existsSync(join(dir, 'deployed')) && statSync(join(dir, 'deployed')).isFile(),
      '只能回滚已成功部署的同环境版本')
  }
  const bundle = join(dir, 'release.tar.gz')
  check(digest(bundle) === manifest.sha256, '归档 SHA256 不一致')
  verifyBundle(bundle)
  return manifest
}

export function releaseTag(action, env, run = execFileSync) {
  const ref = 'refs/tags/' + env.RELEASE_TAG
  const git = args => {
    try {
      return run('git', args, {encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe']}).trim()
    } catch {
      throw new Error('Git 标签操作失败，请核对远端标签和 SCM 凭据')
    }
  }
  check(/^[a-f0-9]{40}$/.test(env.REVISION), 'Git 提交无效')
  if (action === 'verify-tag') {
    check(env.SOURCE_TAG === env.RELEASE_TAG, '回滚标签不一致')
    const peeled = ref + '^{}'
    check(git(['ls-remote', '--exit-code', env.REPO_URL, peeled]) === env.REVISION + '\t' + peeled,
      '远端注释标签与归档提交不一致')
    return
  }
  check(action === 'push-tag' && !env.SOURCE_TAG && git(['rev-parse', 'HEAD']) === env.REVISION, '禁止更改历史标签或发布其他提交')
  git(['-c', 'user.name=Jenkins', '-c', 'user.email=jenkins@localhost', 'tag', '-a', env.RELEASE_TAG, env.REVISION,
    '-m', '若依 ' + env.TARGET + ' #' + env.BUILD_NUMBER + ' ' + env.REVISION])
  git(['push', env.REPO_URL, ref + ':' + ref])
}

export function main(action, env = process.env) {
  const target = env.TARGET
  check((target === 'prod' && env.BRANCH_NAME === 'master') || (target === 'test' && env.BRANCH_NAME === 'test'),
    '分支与环境不一致')
  check(new RegExp('^' + target + '-[0-9]{8}-[0-9]{6}-[1-9][0-9]*$').test(env.RELEASE_TAG), '发布标签无效')
  if (action === 'config') return JSON.stringify(managed(env).summary)
  if (action === 'verify-tag' || action === 'push-tag') return releaseTag(action, env)
  const root = env.ARCHIVE_ROOT
  check(isAbsolute(root) && resolve(root) === root && root.split(sep).length >= 3 &&
    !root.startsWith(process.cwd() + sep) && root !== process.cwd(), '归档目录必须位于工作区外')
  const dir = join(root, target, env.RELEASE_TAG)
  if (action === 'archive') archive(dir, env)
  const manifest = verify(dir, env)
  if (action === 'deploy') {
    check(env.CONFIG_SHA, '缺少配置预检摘要')
    check(env.SSH_AUTH_SOCK, '需要 Jenkins SSH Agent 提供部署凭据')
    const {summary, config} = managed(env, env.CONFIG_SHA)
    check(summary.archiveRoot === root && summary.api === manifest.api && summary.pcApi === manifest.pcApi, '受管配置不匹配')
    const plan = {config, manifest, id: randomBytes(16).toString('hex'), bundle: join(dir, 'release.tar.gz'),
      composeSha: digest(composeFile)}
    const remote = ssh(plan.config, env.KNOWN_HOSTS)
    try {
      deploy(remote, plan)
    } finally {
      remote.close()
    }
  } else if (action === 'record') {
    writeFileSync(join(dir, 'deployed'), '', {flag: 'wx', mode: 0o600})
  } else {
    check(action === 'verify' || action === 'archive', '未知发布操作')
    return manifest.revision
  }
}

if (import.meta.main) {
  try {
    const result = main(process.argv[2])
    if (result) console.log(result)
  } catch (error) {
    console.error(error.message)
    if (error instanceof AggregateError) for (const issue of error.errors) console.error(issue.message)
    process.exitCode = 1
  }
}
