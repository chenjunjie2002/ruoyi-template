/** 对照 Java 配置绑定校验示例和虚构配置。只解析本地文本，不启动应用或连接任何服务。 */
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {test} from 'node:test'

import {validate} from '../../scripts/jenkins/runtime-config.mjs'

const template = readFileSync(new URL('../../scripts/jenkins/env-examples/runtime.yml.example', import.meta.url), 'utf8')
const fields = {
  REPLACE_PROFILE: 'test',
  REPLACE_MYSQL_HOST: 'mysql.test.internal',
  REPLACE_MYSQL_DATABASE: 'ruoyi_test',
  REPLACE_MYSQL_USER: 'unituser',
  REPLACE_MYSQL_PASSWORD: 'unit # mysql: password',
  REPLACE_REDIS_HOST: 'redis.test.internal',
  REPLACE_REDIS_PASSWORD: 'unit-redis-password',
  REPLACE_TOKEN_SECRET: 'simulated-token-not-a-real-secret',
  REPLACE_PUBLIC_API: 'https://api.example.org/stage-api',
  REPLACE_HOLIDAY_URL: 'https://calendar.example.org/data'
}

function example(overrides = {}) {
  const values = {...fields, ...overrides}
  return template.replace(/REPLACE_[A-Z_]+/g, key => values[key] ?? key)
}

function rejectChanges(changes) {
  const config = validate(example(), 'test')
  for (const [path, value] of changes) {
    const current = structuredClone(config)
    const keys = path.split('.')
    const key = keys.pop()
    const parent = keys.reduce((obj, name) => obj[name], current)
    parent[key] = value
    assert.throws(() => validate(JSON.stringify(current), 'test'), /后端运行配置无效/, path)
  }
}

test('两个环境使用同一份完整模板，容器端口和挂载点由 Compose 提供', () => {
  const config = validate(Buffer.from(example()), 'test')
  assert.equal(config.spring.datasource.druid.master.password, fields.REPLACE_MYSQL_PASSWORD)
  assert.equal(config.spring.profiles, undefined)
  assert.equal(config.server.port, undefined)
  assert.equal(config.ruoyi.profile, undefined)
  assert.equal(config.xxl.job['log-path'], undefined)
  assert.equal(config.xxl.job.enabled, false)
  assert.equal(config.storage.type, 'local')
  assert.equal(config.xss.enabled, true)
  assert.equal(config.logging.level['com.ruoyi'], 'info')
  assert.equal(config.spring.output.ansi.enabled, 'never')
  assert.equal(config.spring.cloud.openfeign.client.config['holiday-cn'].readTimeout, 10000)
  const source = example({REPLACE_PROFILE: 'prod', REPLACE_PUBLIC_API: 'https://api.example.org/prod-api'})
  assert.equal(validate(source, 'prod').storage['local-url'], 'https://api.example.org/prod-api')
})

test('原始示例、任意遗漏的占位符和外部环境变量都不会通过校验', () => {
  assert.throws(() => validate(template, 'test'), /占位符/)
  for (const name of Object.keys(fields)) {
    assert.ok(template.includes(name), name)
    assert.throws(() => validate(example({[name]: name}), 'test'), /占位符/, name)
  }
  assert.throws(() => validate(example({REPLACE_MYSQL_PASSWORD: '$' + '{DB_PASSWORD}'}), 'test'), /占位符/)
})

test('拒绝跨环境配置、额外配置来源和重复的 Spring 键', () => {
  assert.throws(() => validate(example(), 'prod'), /on-profile/)
  assert.throws(() => validate(example({REPLACE_PROFILE: 'dev'}), 'dev'), /on-profile/)
  assert.throws(() => validate(example() + '\nspring.config.activate.on-profile: prod\n', 'test'), /点分/)
  rejectChanges([
    ['spring.config.activate.on-profile', undefined], ['spring.profiles', {default: 'dev'}],
    ['spring.config.import', 'file:other.yml'], ['storage.local-url', 'https://api.example.org/prod-api'],
    ['storage.local-url', 'https://api.example.invalid/stage-api'], ['storage.local-url', 'http://api.example.org/stage-api']
  ])
})

test('逐个移除 Java 通过 @Value 注入的 Druid 字段都会失败', () => {
  const source = readFileSync(new URL('../../server/ruoyi-framework/src/main/java/com/ruoyi/framework/config/properties/DruidProperties.java', import.meta.url), 'utf8')
  const keys = [...source.matchAll(/@Value\("\$\{(spring\.datasource\.druid\.\w+)\}"\)/g)].map(match => match[1])
  assert.equal(keys.length, 13)
  rejectChanges(keys.map(key => [key, undefined]))
})

test('检查 MySQL、Redis 的连接参数及可选从库和监控账号', () => {
  const master = 'spring.datasource.druid.master.'
  const redis = 'spring.data.redis.'
  rejectChanges([
    [master + 'url', 'jdbc:mysql://db.example.org:3306/'], [master + 'url', 'jdbc:postgresql://db/test'],
    [master + 'username', ''], [master + 'password', undefined], ['spring.datasource.druid.slave.enabled', true],
    ['spring.datasource.druid.maxActive', 2], ['spring.datasource.druid.socketTimeout', 2147483648],
    ['spring.datasource.druid.statViewServlet.enabled', true], [redis + 'host', ' '],
    [redis + 'port', 0], [redis + 'port', 65536], [redis + 'database', -1], [redis + 'password', null]
  ])
  const unquoted = example().replace("'unit-redis-password'", 'yes')
  assert.throws(() => validate(unquoted, 'test'), /redis.password/)
})

test('JAR 不携带配置时必需的业务参数、Mapper、登录规则和安全过滤器不可缺失', () => {
  rejectChanges([
    ['ruoyi.name', undefined], ['ruoyi.captchaType', 'unknown'], ['ruoyi.oper-log.mode', 'rocketmq'],
    ['token.header', ''], ['token.secret', '   '], ['token.expireTime', 0],
    ['user.password.maxRetryCount', -1], ['user.password.lockTime', undefined], ['xss.excludes', undefined],
    ['xss.urlPatterns', undefined], ['referer.allowed-domains', undefined], ['referer.enabled', true],
    ['mybatis-plus.mapperLocations', undefined], ['mybatis-plus.global-config.db-config.logic-delete-value', '0'],
    ['holiday.url', 'invalid'], ['spring.cloud.openfeign.client.config.default.loggerLevel', undefined]
  ])
})

test('业务附件仅要求当前存储类型的配置完整', () => {
  rejectChanges([['storage.type', 'other'], ['storage.type', 'minio'], ['storage.type', 'cos'],
    ['storage.type', 'oss'], ['storage.local-url', '']])
  const config = validate(example(), 'test')
  config.storage = {type: 'oss'}
  config.oss = {region: 'unit', bucket: 'unit', 'access-key-id': 'unit', 'access-key-secret': 'unit'}
  assert.equal(validate(JSON.stringify(config), 'test').storage.type, 'oss')
})

test('解析错误、重复键、多文档、未知标签和字段错误不暴露配置原文', t => {
  const writes = [
    t.mock.method(process, 'emitWarning', () => {}),
    t.mock.method(process.stderr, 'write', () => true),
    t.mock.method(process.stdout, 'write', () => true)
  ]
  const secret = 'PRIVATE_TEST_CANARY'
  for (const bad of ['key: [' + secret, 'key: ' + secret + '\nkey: other', '---\nkey: ' + secret,
    'key: !unknown ' + secret]) {
    assert.throws(() => validate(example() + '\n' + bad, 'test'), error =>
      error.message.includes('YAML') && !error.stack.includes(secret) && !error.cause)
  }
  assert.throws(() => validate(example({REPLACE_PUBLIC_API: 'https://bad:port/' + secret}), 'test'),
    error => !error.stack.includes(secret) && !error.cause)
  assert.throws(() => validate(Buffer.from([0xff]), 'test'), /YAML/)
  for (const write of writes) assert.equal(write.mock.callCount(), 0)
})
