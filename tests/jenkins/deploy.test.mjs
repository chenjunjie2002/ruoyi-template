/** 纯内存目标机。所有 SSH、文件传输、Docker 和站点操作均为替身，不启动任何外部进程。 */
import {test} from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {createHash} from 'node:crypto'
import {fileURLToPath} from 'node:url'
import {deploy} from '../../scripts/jenkins/deploy.mjs'

const bundle = fileURLToPath(new URL('../../scripts/jenkins/compose.yaml', import.meta.url))
const compose = readFileSync(bundle)
const sha = data => createHash('sha256').update(data).digest('hex')
const config = {
  target: 'test', root: '/srv/app', uploadRoot: '/data/uploads', logRoot: '/data/logs', httpPort: 18080,
  webRoot: '/var/www/pc', h5Root: '/data/nginx/mobile', image: 'app/java@sha256:' + 'a'.repeat(64)
}
const manifest = {tag: 'test-20261228-110000-1', revision: 'c'.repeat(40), sha256: sha(compose)}
const plan = {
  config, manifest, id: 'e'.repeat(32), composeSha: sha(compose), bundle,
  runtime: Buffer.from('unit-private-data'), nginxConfig: Buffer.from('unit-site-data')
}
const root = config.root + '/test'
const lock = root + '/.deploy.lock'
const stage = root + '/.jenkins/' + plan.id
const current = root + '/current'
const release = root + '/releases/' + manifest.tag + '-' + plan.id
const old = root + '/releases/old'
const oldImage = 'app/java@sha256:' + 'b'.repeat(64)
const oldId = 'd'.repeat(64)
const newId = 'a'.repeat(64)

function fixture(options = {}) {
  const dirs = new Set([root, '/var/www', '/data/nginx', config.uploadRoot, config.logRoot])
  const files = new Map()
  const links = new Map()
  const events = []
  const commands = []
  const transfers = []
  const exists = path => files.has(path) || links.has(path) || dirs.has(path)

  function extract(path) {
    for (const name of ['web/index.html', 'web/version.json', 'h5/index.html', 'h5/version.json', 'private/ruoyi-admin.jar']) {
      files.set(path + '/' + name, Buffer.from(name))
    }
    files.set(path + '/private/compose.yaml', compose)
  }

  if (options.previous) {
    dirs.add(root + '/releases')
    extract(old)
    files.set(old + '/private/runtime.yml', Buffer.from('old-runtime'))
    files.set(old + '/private/nginx.conf', Buffer.from('old-site'))
    files.set(old + '/private/compose.env', Buffer.from([
      'JAVA_IMAGE=' + oldImage, 'RUN_AS=1000:1000', 'PROFILE=test', 'HTTP_PORT=18088', 'APP_DIR=' + old + '/private',
      'UPLOAD_ROOT=' + config.uploadRoot, 'LOG_ROOT=' + config.logRoot
    ].join('\n')))
    links.set(current, old)
    links.set(config.webRoot, current + '/web')
    links.set(config.h5Root, current + '/h5')
  }

  function docker(args, timeout) {
    if (args[1] === 'ps') return options.occupied ? newId : ''
    if (args[1] === 'image') {
      if (options.missing === args.at(-1)) throw new Error('镜像不存在')
      return options.volume ? '{"/data":{}}' : 'null'
    }
    if (args[1] === 'inspect') {
      const prior = args.at(-1) === oldId
      const actual = {
        status: 'running', started: 'now', restarts: 0, image: prior ? oldImage : config.image,
        user: '1000:1000', project: 'ruoyi-test', service: 'backend',
        ...(prior ? options.previousState : options.state)
      }
      return Object.values(actual).join(' ')
    }
    assert.equal(args[1], 'compose')
    const path = args[args.indexOf('-f') + 1].slice(0, -'/private/compose.yaml'.length)
    const prior = path === old
    const action = args[args.indexOf('-f') + 2]
    const image = prior ? oldImage : config.image
    switch (action) {
      case 'config': {
        const service = {
          image, user: '1000:1000',
          ports: [{target: 8080, published: prior ? '18088' : '18080', protocol: 'tcp', host_ip: '127.0.0.1'}],
          environment: {
            SERVER_PORT: '8080', SPRING_PROFILES_ACTIVE: 'test', SPRING_CONFIG_LOCATION: 'file:/app/runtime.yml',
            RUOYI_PROFILE: '/home/ruoyi/uploads/public', XXL_JOB_LOGPATH: '/home/ruoyi/logs/xxl-job'
          },
          volumes: [
            {type: 'bind', source: path + '/private/runtime.yml', target: '/app/runtime.yml', read_only: true},
            {type: 'bind', source: path + '/private/ruoyi-admin.jar', target: '/app/ruoyi-admin.jar', read_only: true},
            {type: 'bind', source: config.uploadRoot, target: '/home/ruoyi/uploads'},
            {type: 'bind', source: config.logRoot, target: '/home/ruoyi/logs'}
          ]
        }
        options.changeService?.(service)
        return JSON.stringify({services: {backend: service}})
      }
      case 'up':
        assert.equal(timeout, 180000)
        assert.equal(args.at(-1), 'never')
        events.push(prior ? 'restore-java' : 'start-java')
        if (options.fail === (prior ? 'restore-java' : 'start-java')) throw new Error('启动失败')
        return ''
      case 'down':
        events.push('stop-java')
        return ''
      case 'ps':
        if (prior && args.includes('--all') && options.multiple) return oldId + '\n' + newId
        return prior ? oldId : newId
      case 'logs':
        assert.ok(args.includes('--since') && args.includes('now'))
        return 'Started RuoYiApplication in 5s'
      default: assert.fail(action)
    }
  }

  const remote = {
    test([command, op, path]) {
      assert.equal(command, 'test')
      switch (op) {
        case '-L': return links.has(path)
        case '-e': return exists(path)
        case '-d': return dirs.has(path)
        case '-w': return options.readOnly !== path
        case '-r': case '-x': return true
        default: assert.fail(op)
      }
    },
    put(path, data) {
      assert.ok(!exists(path))
      transfers.push(path)
      if (options.putFailure && path === stage + '/' + options.putFailure) throw new Error('传输中断')
      const bytes = typeof data === 'number' ? readFileSync(data) : data
      files.set(path, options.tampered === path ? Buffer.from('damaged') : bytes)
    },
    run(args, {timeout} = {}) {
      commands.push(args)
      assert.ok(args.every(value => typeof value === 'string' && !/unit-private-data|unit-site-data|[\r\n]/.test(value)))
      const last = args.at(-1)
      switch (args[0]) {
        case 'id': return options.uid ?? '1000'
        case 'realpath': return args.slice(3).map(path => links.get(path) || path).join('\n')
        case 'stat': return args.slice(4).map(path => {
          if (!files.has(path)) throw new Error('缺少文件')
          return (path === options.unsafe ? '81a4' : '8180') + ':1000:1:' + files.get(path).length
        }).join('\n')
        case 'sha256sum': return args.slice(2).map(path => sha(files.get(path)) + '  ' + path).join('\n')
        case 'cat': return files.get(last).toString().trimEnd()
        case 'mkdir':
          if (exists(last)) throw new Error('目录已存在')
          dirs.add(last)
          return ''
        case 'tar':
          events.push('extract')
          extract(last)
          return ''
        case 'chmod': return ''
        case 'install':
          for (const source of args.slice(4, -1)) files.set(last + source.split('/').at(-1), files.get(source))
          return ''
        case 'ln':
          assert.ok(!exists(last))
          links.set(last, args.at(-2))
          return ''
        case 'mv':
          events.push('switch')
          if (options.fail === 'switch' || options.fail === 'restore-java') throw new Error('切换失败')
          links.set(last, links.get(args.at(-2)))
          links.delete(args.at(-2))
          if (['reply', 'unknown'].includes(options.fail)) throw new Error('切换回执丢失')
          return ''
        case 'readlink':
          if (options.fail === 'unknown' && last === current) throw new Error('状态未知')
          return links.get(last)
        case 'rm':
          for (const path of args.slice(args.indexOf('--') + 1)) {
            links.delete(path)
            files.delete(path)
          }
          return ''
        case 'rmdir': dirs.delete(last); return ''
        case 'docker': return docker(args, timeout)
        default: assert.fail('Unexpected command ' + args[0])
      }
    }
  }

  const nginx = {
    preflight() {
      if (options.fail === 'preflight') throw new Error('站点预检失败')
    },
    apply() {
      events.push('apply-nginx')
      if (options.fail === 'foreign-link') links.set(config.h5Root, '/foreign')
      if (options.fail === 'apply-nginx' || options.fail === 'restore-nginx') throw new Error('站点应用失败')
    },
    restore() {
      events.push('restore-nginx')
      if (options.fail === 'restore-nginx') throw new Error('站点恢复失败')
    }
  }
  return {dirs, files, links, events, transfers, commands, run: () => deploy(remote, plan, nginx)}
}

function assertClean(fixture, saved = false) {
  assert.equal(fixture.dirs.has(stage), false)
  assert.equal([...fixture.files.keys()].some(path => path.startsWith(stage + '/')), false)
  for (const file of ['runtime.yml', 'nginx.conf']) {
    assert.equal(fixture.files.has(release + '/private/' + file), saved)
  }
}

test('空机只预建目录，制品与受管配置单独传输，Java 和 Nginx 就绪再切换两个站点', () => {
  const f = fixture()
  f.run()
  assert.deepEqual(f.events, ['extract', 'start-java', 'apply-nginx', 'switch'])
  assert.equal(f.links.get(current), release)
  assert.equal(f.links.get(config.webRoot), current + '/web')
  assert.equal(f.links.get(config.h5Root), current + '/h5')
  assert.deepEqual(f.files.get(release + '/private/runtime.yml'), plan.runtime)
  assert.deepEqual(f.files.get(release + '/private/nginx.conf'), plan.nginxConfig)
  assert.equal(f.files.has(root + '/runtime.yml'), false)
  assert.equal(f.dirs.has(lock), false)
  assert.ok(f.transfers.every(path => !/\.(sh|mjs|js|py)$/.test(path)))
  const permissions = f.commands.filter(argv => argv[0] === 'chmod')
  assert.deepEqual(permissions, [
    ['chmod', '0700', '--', release + '/private'],
    ['chmod', '-R', 'a-x,u=rwX,go=rX', '--', release + '/web', release + '/h5'],
    ['chmod', '0755', '--', release]
  ])
  assertClean(f, true)
})

test('历史回滚加载本次配置，已停机的旧容器可替换，保留原版快照', () => {
  const f = fixture({previous: true, previousState: {status: 'exited'}})
  f.run()
  assert.equal(f.links.get(current), release)
  assert.equal(f.files.get(old + '/private/runtime.yml').toString(), 'old-runtime')
  assert.deepEqual(f.files.get(release + '/private/runtime.yml'), plan.runtime)
})

test('锁被占用时不部署，不清理其他发布任务', () => {
  const f = fixture()
  f.dirs.add(lock)
  f.files.set(lock + '/owner', Buffer.from('another'))
  assert.throws(f.run, /目录已存在/)
  assert.equal(f.files.get(lock + '/owner').toString(), 'another')
  assert.deepEqual(f.events, [])
})

test('宿主机数据路径缺失或链接重定向时拒绝部署', () => {
  const f = fixture()
  f.dirs.delete(config.uploadRoot)
  assert.throws(f.run, /目录缺失/)
  f.dirs.add(config.uploadRoot)
  f.links.set(config.uploadRoot, '/other')
  assert.throws(f.run, /链接/)
  assert.deepEqual(f.events, [])
})

test('不覆盖已有 PC 或 H5 站点目录及错误软链', () => {
  const f = fixture()
  f.dirs.add(config.h5Root)
  assert.throws(f.run, /拒绝接管/)
  f.dirs.delete(config.h5Root)
  f.links.set(config.webRoot, '/foreign')
  assert.throws(f.run, /拒绝接管/)
  assert.equal(f.links.get(config.webRoot), '/foreign')
})

for (const [title, options] of [
  ['发布账号为 root', {uid: '0'}],
  ['已有停止容器', {occupied: true}],
  ['没有上传路径写权限', {readOnly: config.uploadRoot}],
  ['站点配置预检失败', {fail: 'preflight'}],
  ['上版镜像不存在', {previous: true, missing: oldImage}],
  ['新镜像未预装', {missing: config.image}],
  ['镜像声明匿名卷', {volume: true}],
  ['旧容器归属异常', {previous: true, previousState: {project: 'foreign'}}],
  ['旧容器镜像不一致', {previous: true, previousState: {image: config.image}}],
  ['旧容器不唯一', {previous: true, multiple: true}],
  ['旧容器重启中', {previous: true, previousState: {status: 'restarting'}}],
  ['运行配置传输中断', {putFailure: 'runtime.yml'}],
  ['运行配置权限过宽', {unsafe: stage + '/runtime.yml'}],
  ['站点配置权限过宽', {unsafe: stage + '/nginx.conf'}],
  ['归档摘要异常', {tampered: stage + '/release.tar.gz'}],
  ['运行配置摘要异常', {tampered: stage + '/runtime.yml'}],
  ['站点配置摘要异常', {tampered: stage + '/nginx.conf'}]
]) {
  test(title + '时不解包、不启动容器', () => {
    const f = fixture(options)
    assert.throws(f.run)
    assert.deepEqual(f.events, [])
    assertClean(f)
    assert.equal(f.dirs.has(lock), false)
  })
}

for (const [title, changeService] of [
  ['挂载类型', service => { service.volumes[0].type = 'volume' }],
  ['上传目录', service => { service.volumes[2].source = '/tmp' }],
  ['配置只读权限', service => { service.volumes[0].read_only = false }],
  ['宿主机端口', service => { service.ports[0].published = '1' }],
  ['监听地址', service => { service.ports[0].host_ip = '0.0.0.0' }],
  ['运行账号', service => { service.user = '0:0' }],
  ['Java 镜像', service => { service.image = oldImage }],
  ['环境配置', service => { service.environment.SPRING_PROFILES_ACTIVE = 'prod' }]
]) {
  test('实际 Compose ' + title + '与预期不符时中止并清理配置', () => {
    const f = fixture({changeService})
    assert.throws(f.run)
    assert.deepEqual(f.events, ['extract'])
    assertClean(f)
  })
}

test('首次启动失败停止容器，只撤销新建的站点链接', () => {
  const f = fixture({fail: 'start-java'})
  f.links.set(config.webRoot, current + '/web')
  assert.throws(f.run, /启动失败/)
  assert.deepEqual(f.events, ['extract', 'start-java', 'stop-java'])
  assert.equal(f.links.get(config.webRoot), current + '/web')
  assert.equal(f.links.has(config.h5Root), false)
  assertClean(f)
})

for (const [title, options] of [
  ['候选容器重启', {state: {restarts: 1}}],
  ['运行用户异常', {state: {user: '0:0'}}],
  ['应用 Nginx 失败', {fail: 'apply-nginx'}],
  ['切换 current 失败', {fail: 'switch'}],
  ['Nginx 恢复失败', {fail: 'restore-nginx'}],
  ['容器恢复失败', {fail: 'restore-java'}]
]) {
  test(title + '时恢复旧版并保留其配置', () => {
    const f = fixture({...options, previous: true})
    assert.throws(f.run)
    assert.equal(f.events.at(-1), 'restore-java')
    if (options.fail) assert.equal(f.events.at(-2), 'restore-nginx')
    assert.equal(f.links.get(current), old)
    assert.equal(f.files.get(old + '/private/runtime.yml').toString(), 'old-runtime')
    const retained = options.fail?.startsWith('restore-') ?? false
    assert.equal(f.dirs.has(lock), retained)
    assertClean(f, retained)
  })
}

test('切换前站点被更换时恢复后端，不删除他人新建的入口', () => {
  const f = fixture({fail: 'foreign-link'})
  assert.throws(f.run, /异常链接/)
  assert.equal(f.links.get(config.h5Root), '/foreign')
  assert.equal(f.links.has(config.webRoot), false)
  assert.equal(f.links.has(current), false)
  assert.deepEqual(f.events.slice(-2), ['restore-nginx', 'stop-java'])
  assertClean(f)
})

test('未能核对切换状态时保持原地，保留锁和受限配置快照', () => {
  const f = fixture({fail: 'unknown'})
  assert.throws(f.run, /无法确认 current/)
  assert.equal(f.dirs.has(lock), true)
  assert.equal(f.events.at(-1), 'switch')
  assertClean(f, true)
})

test('切换完成但 SSH 未返回结果时核对链接，避免误撤销已生效版本', () => {
  const f = fixture({previous: true, fail: 'reply'})
  f.run()
  assert.equal(f.links.get(current), release)
  assert.equal(f.events.at(-1), 'switch')
  assertClean(f, true)
})
