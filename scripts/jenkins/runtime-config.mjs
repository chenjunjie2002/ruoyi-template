/** Jenkins 节点在下发前检查完整的 Spring 运行配置，不在目标机安装任何解析工具。 */
import {parseDocument} from 'yaml'

const apiPaths = {test: '/stage-api', prod: '/prod-api'}
const druid = 'spring.datasource.druid'
const redis = 'spring.data.redis'
const isBoolean = value => typeof value === 'boolean'
const isJavaInt = value => Number.isInteger(value) && value >= -2147483648 && value <= 2147483647
const isPort = value => Number.isInteger(value) && value > 0 && value <= 65535
const storageKeys = {
  local: ['storage.local-url'],
  minio: ['storage.minio.endpoint', 'storage.minio.bucket', 'storage.minio.region',
    'storage.minio.access-key', 'storage.minio.secret-key'],
  cos: ['storage.cos.region', 'storage.cos.bucket', 'storage.cos.secret-id', 'storage.cos.secret-key'],
  oss: ['oss.region', 'oss.bucket', 'oss.access-key-id', 'oss.access-key-secret']
}

// 错误只包含代码中指定的字段名。禁止拼接解析器异常、用户提供的键名或配置值。
function requireSetting(valid, field) {
  if (!valid) throw new Error('后端运行配置无效，请检查 ' + field)
}

function load(source) {
  try {
    const text = typeof source === 'string' ? source : new TextDecoder('utf-8', {fatal: true}).decode(source)
    // parse() 会把警告直接写入日志，改用文档接口检查，保留重复键及多文档错误。
    // 与 SnakeYAML 的布尔值、日期、数字识别方式一致，密码等字符串需按模板加引号。
    const doc = parseDocument(text, {version: '1.1', logLevel: 'error', prettyErrors: false, stringKeys: true})
    if (!doc.errors.length && !doc.warnings.length) return doc.toJS({maxAliasCount: 0})
  } catch {
    // 解析器异常可能包含带有密码或密钥的原文。
  }
  throw new Error('后端运行配置无效，请检查 YAML 格式或编码')
}

function checkValues(value, prefix = '') {
  if (typeof value === 'string') {
    requireSetting(!/REPLACE_|\$\{|^change[_-]?me$/i.test(value), '未替换的占位符')
  } else if (value && typeof value === 'object') {
    for (const [key, child] of Object.entries(value)) {
      // 避免 Spring 将同名的嵌套配置和点分配置展开成同一个键。
      requireSetting(!key.includes('.') || prefix === 'logging.level.', '重复或点分配置项')
      checkValues(child, prefix + key + '.')
    }
  }
}

function field(config, path, valid = value => typeof value === 'string' && value.trim()) {
  const value = path.split('.').reduce((obj, key) => obj?.[key], config)
  requireSetting(valid(value), path)
  return value
}

function address(config, path, jdbc = false) {
  const raw = field(config, path)
  const value = jdbc ? raw.slice('jdbc:'.length) : raw
  requireSetting(!/\s/.test(raw) && (jdbc ? raw.startsWith('jdbc:mysql://') : /^https?:\/\//.test(raw))
    && URL.canParse(value), path)
  const url = new URL(value)
  requireSetting(url.hostname && !url.hostname.endsWith('.invalid') && url.port !== '0'
    && !url.username && !url.password && !url.hash, path)
  return url
}

function checkDataSources(config) {
  for (const db of ['master', 'slave']) {
    const prefix = druid + '.' + db + '.'
    if (db === 'slave' && !field(config, prefix + 'enabled', isBoolean)) continue
    const url = address(config, prefix + 'url', true)
    requireSetting(/^\/[^/]+$/.test(url.pathname), prefix + 'url')
    field(config, prefix + 'username')
    field(config, prefix + 'password')
  }
  // DruidProperties 通过 @Value 精确匹配以下驼峰键名。
  for (const name of ['initialSize', 'minIdle', 'maxActive', 'maxWait', 'connectTimeout', 'socketTimeout',
    'timeBetweenEvictionRunsMillis', 'minEvictableIdleTimeMillis', 'maxEvictableIdleTimeMillis']) {
    field(config, druid + '.' + name, isJavaInt)
  }
  const {initialSize, minIdle, maxActive} = config.spring.datasource.druid
  requireSetting(initialSize >= 0 && minIdle >= 0 && maxActive >= Math.max(1, initialSize, minIdle), druid + '.maxActive')
  field(config, druid + '.validationQuery')
  for (const name of ['testWhileIdle', 'testOnBorrow', 'testOnReturn']) {
    field(config, druid + '.' + name, isBoolean)
  }
  if (field(config, druid + '.statViewServlet.enabled', isBoolean)) {
    field(config, druid + '.statViewServlet.login-username')
    field(config, druid + '.statViewServlet.login-password')
  }
  field(config, 'spring.cache.type', value => value === 'redis')
  const host = field(config, redis + '.host')
  requireSetting(!/[\s/@]|\.invalid$/i.test(host), redis + '.host')
  field(config, redis + '.port', isPort)
  field(config, redis + '.database', value => isJavaInt(value) && value >= 0)
  field(config, redis + '.password')
}

/**
 * 解析并校验 Jenkins Managed file，返回结果只用于内存中核对配置，禁止输出到控制台。
 * @param {Buffer|string} source 原始 YAML 文件
 * @param {'test'|'prod'} target 发布目标
 */
export function validate(source, target) {
  const config = load(source)
  checkValues(config)
  const marker = 'spring.config.activate.on-profile'
  requireSetting(Object.hasOwn(apiPaths, target) && field(config, marker) === target, marker)
  requireSetting(!Object.hasOwn(config.spring, 'profiles') && !Object.hasOwn(config.spring.config, 'import'), 'spring.config')
  field(config, 'server.servlet.context-path', value => value === '/')
  for (const key of ['ruoyi.name', 'ruoyi.version', 'spring.messages.basename', 'token.header',
    'token.secret', 'xss.excludes', 'xss.urlPatterns', 'mybatis-plus.typeAliasesPackage',
    'mybatis-plus.mapperLocations', 'mybatis-plus.configLocation', 'spring.datasource.type',
    'spring.datasource.driverClassName', 'spring.cloud.openfeign.client.config.default.loggerLevel']) {
    field(config, key)
  }
  for (const key of ['token.expireTime', 'user.password.maxRetryCount', 'user.password.lockTime']) {
    field(config, key, value => isJavaInt(value) && value > 0)
  }
  field(config, 'ruoyi.captchaType', value => ['math', 'char'].includes(value))
  const mode = field(config, 'ruoyi.oper-log.mode', value => ['async', 'rocketmq'].includes(value))
  if (mode === 'rocketmq') {
    field(config, 'ruoyi.oper-log.name-server')
    field(config, 'ruoyi.oper-log.topic')
  }
  const logic = 'mybatis-plus.global-config.db-config.'
  field(config, logic + 'logic-delete-field', value => value === 'delFlag')
  field(config, logic + 'logic-not-delete-value', value => value === '0')
  field(config, logic + 'logic-delete-value', value => value === '1')
  if (field(config, 'xxl.job.enabled', isBoolean)) {
    for (const key of ['admin-addresses', 'access-token', 'appname']) field(config, 'xxl.job.' + key)
    field(config, 'xxl.job.port', isPort)
  }
  field(config, 'xss.enabled', isBoolean)
  const referer = field(config, 'referer.enabled', isBoolean)
  field(config, 'referer.allowed-domains', value => typeof value === 'string' && (!referer || value.trim()))
  address(config, 'holiday.url')
  checkDataSources(config)
  const type = field(config, 'storage.type')
  requireSetting(Object.hasOwn(storageKeys, type), 'storage.type')
  for (const name of storageKeys[type]) field(config, name)
  if (type === 'local') {
    const url = address(config, 'storage.local-url')
    requireSetting(url.protocol === 'https:' && url.pathname === apiPaths[target] && !url.search, 'storage.local-url')
  }
  return config
}
