/** Jenkins 构建仅使用对应项目的公开配置。临时副本保留原 npm 构建方式，隔离节点环境。 */
import {execFileSync} from 'node:child_process'
import {createHash} from 'node:crypto'
import {basename, dirname, join} from 'node:path'
import {cpSync, existsSync, lstatSync, mkdirSync, mkdtempSync, readFileSync, realpathSync, rmSync, writeFileSync} from 'node:fs'

const publicLinks = ['VITE_SITE_URL', 'VITE_PRIVACY_URL', 'VITE_AGREEMENT_URL']
const projects = {
  'pc-web': {prefix: 'PC', test: 'staging', prod: 'production', extra: ['VITE_BUILD_COMPRESS']},
  mini: {prefix: 'MINI', test: 'test', prod: 'production', extra: ['VITE_WEIXIN_APPID', ...publicLinks]}
}
const apiPaths = {test: '/stage-api', prod: '/prod-api'}
const compressions = new Set(['none', 'gzip', 'brotli', 'gzip,brotli', 'brotli,gzip'])
const domain = /^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,63}$/

function requireSetting(valid, reason) {
  if (!valid) throw new Error(reason)
}

/** 官网和协议链接会随客户端公开，禁止本地地址、用户凭据与含认证参数的临时链接。 */
function publicHttps(value) {
  const address = URL.parse(value)
  const authority = /^https:\/\/([^/?#]+)/.exec(value)?.[1]
  if (!address || !authority || address.username || address.password || authority.includes('@')
      || /[\s\\<>"'{}]|%(?![0-9a-f]{2})/i.test(value)) return false
  const host = address.hostname
  if (!domain.test(host) || host.length > 253 || /\.(invalid|localhost|local|internal|lan)$/.test(host)) return false
  for (const key of address.searchParams.keys()) {
    if (/^(?:access[_-]?token|api[_-]?key|token|password|secret|signature|authorization)$/i.test(key)) return false
  }
  return true
}

/**
 * 从同一份 Managed file 内容核对摘要、白名单及环境。错误消息不回显文件内容。
 * @param {string} path Jenkins 提供的文件路径
 * @param {'pc-web'|'mini'} project 前端目录
 * @param {'test'|'prod'} target 发布环境
 * @param {string} [expectedSha] 构建时必传的预检 SHA256
 * @returns {Record<string, string>} 可公开的 Vite 变量
 */
export function settings(path, project, target, expectedSha) {
  requireSetting(Object.hasOwn(projects, project) && Object.hasOwn(apiPaths, target), '前端项目或环境无效')
  const raw = readFileSync(path)
  if (expectedSha !== undefined) {
    requireSetting(createHash('sha256').update(raw).digest('hex') === expectedSha, project + ' 构建配置已变更')
  }
  const required = new Set(['VITE_APP_TITLE', 'VITE_APP_ENV', 'VITE_APP_BASE_API', ...projects[project].extra])
  const values = {}
  const content = new TextDecoder('utf-8', {fatal: true}).decode(raw)
  for (const [index, source] of content.split(/\r?\n/).entries()) {
    const line = source.trim()
    if (!line || line.startsWith('#')) continue
    const match = /^([A-Z_]+)\s*=\s*(.*)$/.exec(line)
    requireSetting(match && required.delete(match[1]), project + ' 第 ' + (index + 1) + ' 行字段未授权、重复或格式错误')
    values[match[1]] = match[2].replace(/^(['"])(.*)\1$/, '$2')
  }
  requireSetting(!required.size, project + ' 缺少配置 ' + [...required].join(', '))
  requireSetting(/^[\p{L}\p{N}][\p{L}\p{N} _·.（）()-]{0,63}$/u.test(values.VITE_APP_TITLE), 'VITE_APP_TITLE 无效')
  requireSetting(values.VITE_APP_ENV === projects[project][target], 'VITE_APP_ENV 与发布环境不一致')
  const api = values.VITE_APP_BASE_API
  const suffix = apiPaths[target]
  if (project === 'pc-web') {
    requireSetting(api === suffix, 'PC 接口路径与发布环境不一致')
    requireSetting(compressions.has(values.VITE_BUILD_COMPRESS), 'VITE_BUILD_COMPRESS 仅允许 none、gzip、brotli 或两种压缩的组合')
  } else {
    const host = api.slice('https://'.length, -suffix.length)
    requireSetting(api === 'https://' + host + suffix && host.length <= 253 && domain.test(host)
      && !/\.(invalid|localhost)$/.test(host), '移动端需要本环境的 HTTPS API 地址')
    requireSetting(/^wx[a-f0-9]{16}$/.test(values.VITE_WEIXIN_APPID), 'VITE_WEIXIN_APPID 需要公开的小程序 AppID')
    for (const key of publicLinks) requireSetting(publicHttps(values[key]), key + ' 需要不含凭据的公开 HTTPS 地址')
  }
  return values
}

/** uni-app 的清单和网页标题在组件运行前生效。只更新临时配置，保留 pages.json 条件编译指令。 */
function applyMobileConfig(work, {VITE_APP_TITLE: title, VITE_WEIXIN_APPID: appId}) {
  const manifest = join(work, 'src/manifest.json')
  const data = JSON.parse(readFileSync(manifest, 'utf8'))
  data.name = title
  data.h5.title = title
  data['mp-weixin'].appid = appId
  writeFileSync(manifest, JSON.stringify(data))

  const pages = join(work, 'src/pages.json')
  const routing = readFileSync(pages, 'utf8')
  const label = /"navigationBarTitleText"\s*:\s*"(?:若依移动端框架|RuoYi)"/g
  requireSetting(routing.match(label)?.length === 2, '请核对移动端首页和全局标题配置')
  writeFileSync(pages, routing.replace(label, '"navigationBarTitleText": "' + title + '"'))
  const index = join(work, 'index.html')
  const html = readFileSync(index, 'utf8')
  const heading = /<title>[^<]*<\/title>/g
  requireSetting(html.match(heading)?.length === 1, '请核对 H5 标题模板')
  writeFileSync(index, html.replace(heading, '<title>' + title + '</title>'))
}

/** 仅传递启动 npm 需要的系统变量，隔离节点配置、Jenkins 凭据和其他 Managed files。 */
function buildEnvironment(env, workspace, values) {
  const child = {
    ...values, CI: 'true', NODE_ENV: 'production', TZ: 'Asia/Shanghai', HOME: workspace, USERPROFILE: workspace,
    npm_config_offline: 'true', npm_config_update_notifier: 'false'
  }
  for (const key of ['PATH', 'SYSTEMROOT', 'WINDIR', 'COMSPEC', 'PATHEXT', 'TEMP', 'TMP', 'TMPDIR']) {
    if (env[key]) child[key] = env[key]
  }
  return child
}

/**
 * 将临时副本置于当前项目下，由 npm 和 Node 向上查找已安装依赖。
 * 所有平台构建成功后才复制产物，保留当前开发配置与已有 dist。
 * @param {'pc-web'|'mini'} project 前端目录
 * @param {NodeJS.ProcessEnv} env 构建节点环境
 * @param {string} root 仓库根目录
 * @param {typeof execFileSync} run 命令执行器
 */
export function build(project, env = process.env, root = process.cwd(), run = execFileSync) {
  requireSetting(Object.hasOwn(projects, project), '前端项目无效')
  const target = env.TARGET
  const prefix = projects[project].prefix
  const sha = env[prefix + '_ENV_SHA']
  requireSetting(/^[0-9a-f]{64}$/.test(sha), project + ' 缺少预检 SHA256')
  const values = settings(env[prefix + '_ENV_FILE'], project, target, sha)
  const source = realpathSync(join(root, project))
  const mobile = project === 'mini'
  const output = mobile ? join('dist', 'build', target) : 'dist'
  const destination = join(source, output)
  requireSetting(!lstatSync(destination, {throwIfNoEntry: false}), '已有构建产物，请使用 Jenkins 干净检出目录')
  const tasks = mobile ? ['build:h5:' + target, 'build:mp-weixin:' + target] :
    [target === 'test' ? 'build:stage' : 'build:prod']
  const workspace = mkdtempSync(join(source, '.jenkins-'))
  const work = join(workspace, project)
  try {
    const options = {recursive: true, filter: path => !/^(?:\.env.*|.*\.env|node_modules)$/i.test(basename(path))}
    cpSync(join(root, 'shared'), join(workspace, 'shared'), options)
    mkdirSync(work)
    const inputs = ['src', 'index.html', 'package.json', 'tsconfig.json', 'vite.config.ts']
    if (!mobile) inputs.push('public', 'vite')
    for (const name of inputs) cpSync(join(source, name), join(work, name), options)
    if (mobile) applyMobileConfig(work, values)

    const child = buildEnvironment(env, workspace, values)
    for (const task of tasks) {
      const args = process.platform === 'win32'
        ? [process.execPath, [join(dirname(process.execPath), 'node_modules/npm/bin/npm-cli.js'), 'run', task]]
        : ['npm', ['run', task]]
      run(...args, {cwd: work, env: child, stdio: 'inherit'})
    }
    const result = join(work, output)
    for (const entry of mobile ? ['h5/index.html', 'mp-weixin/app.js'] : ['index.html']) {
      requireSetting(existsSync(join(result, entry)), project + ' 构建产物不完整')
    }
    cpSync(result, destination, {recursive: true, force: false, errorOnExist: true})
  } finally {
    requireSetting(dirname(realpathSync(workspace)) === source && basename(workspace).startsWith('.jenkins-'),
      '临时目录发生变化，已阻止清理')
    rmSync(workspace, {recursive: true, force: true, maxRetries: 4})
  }
}

if (import.meta.main) {
  if (process.argv.length !== 4 || process.argv[2] !== 'build') {
    throw new Error('用法 node scripts/jenkins/frontend.mjs build pc-web|mini')
  }
  build(process.argv[3])
}
