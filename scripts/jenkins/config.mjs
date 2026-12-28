/** Jenkins Managed files 校验。公开值进入构建，后端原文不传回 Groovy。 */
import {createHash} from 'node:crypto'
import {readFileSync} from 'node:fs'
import {isAbsolute, relative, resolve, sep} from 'node:path'
import {settings} from './frontend.mjs'
import {validate} from './runtime-config.mjs'

const fileKeys = ['BUILD_CONFIG', 'DEPLOY_CONFIG', 'KNOWN_HOSTS', 'PC_ENV_FILE', 'MINI_ENV_FILE', 'RUNTIME_FILE', 'NGINX_FILE']
const directories = ['root', 'webRoot', 'h5Root', 'uploadRoot', 'logRoot']
const sha = bytes => createHash('sha256').update(bytes).digest('hex')

function check(value, reason) {
  if (!value) throw new Error(reason)
}

function readJson(data, name) {
  try {
    return JSON.parse(data.toString('utf8').replace(/^\uFEFF/, ''))
  } catch {
    throw new Error(name + ' JSON 格式错误')
  }
}

function inside(parent, child) {
  const path = relative(parent, child)
  return path !== '..' && !path.startsWith('..' + sep) && !isAbsolute(path)
}

export function buildPaths(input) {
  const paths = [process.cwd()]
  const result = {}
  for (const key of ['mavenRepository', 'archiveRoot']) {
    const path = input[key]
    check(typeof path === 'string' && isAbsolute(path) && resolve(path) === path &&
      path.split(sep).length >= 3 && !/[\r\n\0]/.test(path), key + ' 需要专用绝对路径')
    check(paths.every(other => !inside(path, other) && !inside(other, path)), '缓存、归档及工作区不能重叠')
    paths.push(path)
    result[key] = path
  }
  return result
}

export function deployConfig(config, target) {
  check(['test', 'prod'].includes(target) && config.target === target, '部署环境不一致')
  check(!Object.hasOwn(config, 'api'), '移动 API 应在 mini 环境文件中设置')
  check(/^[a-z_][a-z0-9_-]*$/.test(config.user ?? ''), 'SSH 用户名无效')
  check(/^[a-zA-Z0-9][a-zA-Z0-9.-]*$/.test(config.host ?? ''), 'SSH 主机名无效')
  for (const port of [config.port, config.httpPort]) {
    check(Number.isInteger(port) && port >= 1 && port <= 65535, '端口无效')
  }
  const paths = []
  for (const key of directories) {
    const path = config[key]
    check(/^(\/[A-Za-z0-9_-][A-Za-z0-9_.-]*){2,}$/.test(path ?? ''), key + ' 需要专用绝对路径')
    check(paths.every(other => other !== path && !path.startsWith(other + '/') && !other.startsWith(path + '/')),
      '发布、站点、上传与日志目录不能重叠')
    paths.push(path)
  }
  check(/^[a-z0-9][a-z0-9./:_-]*@sha256:[a-f0-9]{64}$/.test(config.image ?? ''), 'Java 镜像摘要无效')
  return config
}

function renderNginx(template, config, pcApi, api) {
  const values = {WEB_ROOT: config.webRoot, H5_ROOT: config.h5Root, HTTP_PORT: config.httpPort,
    API_PREFIX: pcApi, MOBILE_HOST: new URL(api).hostname}
  let text = template.toString('utf8').replace(/^\uFEFF/, '')
  for (const [key, value] of Object.entries(values)) {
    const marker = '@@' + key + '@@'
    check(text.includes(marker), 'Nginx 模板缺少参数 ' + key)
    text = text.replaceAll(marker, String(value))
  }
  check(!/@@|REPLACE_|\0/.test(text), '请核对 Nginx 模板占位符')
  return Buffer.from(text)
}

export function managed(env, expected) {
  const files = {}
  const hashes = {}
  for (const name of fileKeys) {
    check(env[name], '未绑定配置 ' + name)
    files[name] = readFileSync(env[name])
    check(files[name].length, name + ' 不能为空')
    hashes[name] = sha(files[name])
  }
  const digest = sha(JSON.stringify(hashes))
  if (expected !== undefined) check(expected === digest, '配置在本次构建期间发生了变更，请重新构建')
  const config = deployConfig(readJson(files.DEPLOY_CONFIG, '部署配置'), env.TARGET)
  const build = buildPaths(readJson(files.BUILD_CONFIG, '构建配置'))
  const pcApi = settings(env.PC_ENV_FILE, 'pc-web', env.TARGET, hashes.PC_ENV_FILE).VITE_APP_BASE_API
  const api = settings(env.MINI_ENV_FILE, 'mini', env.TARGET, hashes.MINI_ENV_FILE).VITE_APP_BASE_API
  const runtime = files.RUNTIME_FILE
  const backend = validate(runtime, env.TARGET)
  if (backend.storage.type === 'local') {
    check(backend.storage['local-url'] === api, '本地存储公开地址与移动 API 不一致')
  }
  const nginxConfig = renderNginx(files.NGINX_FILE, config, pcApi, api)
  const {webRoot, h5Root, uploadRoot, logRoot} = config
  const summary = {...build, digest, pcDigest: hashes.PC_ENV_FILE, miniDigest: hashes.MINI_ENV_FILE,
    pcApi, api, webRoot, h5Root, uploadRoot, logRoot}
  return {summary, config, runtime, nginxConfig}
}
