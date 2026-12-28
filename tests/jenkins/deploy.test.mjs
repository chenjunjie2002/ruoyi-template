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
  webRoot: '/var/www/pc', h5Root: '/data/www/mobile'
}
const manifest = {
  tag: 'test-20261228-110000-1', revision: 'c'.repeat(40), sha256: sha(compose), imageId: 'sha256:' + 'a'.repeat(64)
}
const plan = {config, manifest, id: 'e'.repeat(32), composeSha: sha(compose), bundle}
const image = 'ruoyi-backend:' + manifest.tag
const oldManifest = {tag: 'test-20261227-110000-2', imageId: 'sha256:' + 'b'.repeat(64), revision: 'd'.repeat(40)}
const root = config.root + '/test'
const lock = root + '/.deploy.lock'
const stage = root + '/.jenkins/' + plan.id
const current = root + '/current'
const release = root + '/releases/' + manifest.tag + '-' + plan.id
const old = root + '/releases/old'
const oldImage = 'ruoyi-backend:' + oldManifest.tag
const oldId = 'd'.repeat(64)
const newId = 'a'.repeat(64)

function fixture(options = {}) {
  const dirs = new Set([root, '/var/www', '/data/www', config.uploadRoot, config.logRoot])
  const files = new Map()
  const links = new Map()
  const events = []
  const commands = []
  const transfers = []
  const exists = path => files.has(path) || links.has(path) || dirs.has(path)

  function extract(path) {
    for (const name of ['web', 'h5', 'private']) dirs.add(path + '/' + name)
    for (const name of ['web/index.html', 'web/version.json', 'h5/index.html', 'h5/version.json', 'private/backend.tar']) {
      files.set(path + '/' + name, Buffer.from(name))
    }
    files.set(path + '/private/compose.yaml', compose)
  }

  if (options.previous) {
    dirs.add(root + '/releases')
    dirs.add(old)
    dirs.add(old + '/private')
    files.set(old + '/private/compose.yaml', compose)
    files.set(old + '/private/manifest.json', Buffer.from(JSON.stringify(oldManifest)))
    files.set(old + '/private/compose.env', Buffer.from([
      'BACKEND_IMAGE=' + oldImage, 'RUN_AS=1000:1000', 'PROFILE=test', 'HTTP_PORT=18088',
      'UPLOAD_ROOT=' + config.uploadRoot, 'LOG_ROOT=' + config.logRoot
    ].join('\n')))
    links.set(current, old)
  }
  if (options.previous || options.existing) {
    for (const path of [config.webRoot, config.h5Root]) {
      dirs.add(path)
      files.set(path + '/index.html', Buffer.from('old-' + path))
      files.set(path + '/stale.js', Buffer.from('stale'))
    }
  }

  function move(from, to) {
    assert(dirs.has(from), '移动目录不存在 ' + from)
    assert(!exists(to), '不覆盖已有目录 ' + to)
    dirs.delete(from)
    dirs.add(to)
    for (const [name, content] of [...files]) {
      if (name.startsWith(from + '/')) {
        files.set(to + name.slice(from.length), content)
        files.delete(name)
      }
    }
  }

  function docker(args, timeout) {
    if (args[1] === 'ps') return options.occupied ? newId : ''
    if (args[1] === 'image') {
      if (args[2] === 'load') {
        events.push('load')
        assert.equal(args[4], release + '/private/backend.tar')
        assert(files.has(args[4]))
        if (options.fail === 'load') throw new Error('导入失败')
        return ''
      }
      assert.equal(args[2], 'inspect')
      if (options.missing === args.at(-1)) throw new Error('镜像不存在')
      const prior = args.at(-1) === oldImage
      const data = prior ? oldManifest : manifest
      if (!prior) {
        assert.equal(args.at(-1), image)
        assert(events.includes('load'))
      }
      return JSON.stringify([{Id: options.imageId ?? data.imageId, Config: {
        Labels: {'org.opencontainers.image.revision': options.revision ?? data.revision,
          'ruoyi.environment': options.profile ?? 'test'},
        Volumes: options.volume ? {'/data': {}} : undefined
      }}])
    }
    if (args[1] === 'inspect') {
      const prior = args.at(-1) === oldId
      const actual = {
        status: 'running', started: 'now', restarts: 0, image: prior ? oldImage : image,
        user: '1000:1000', project: 'ruoyi-test', service: 'backend',
        imageId: prior ? oldManifest.imageId : manifest.imageId,
        ...(prior ? options.previousState : options.state)
      }
      return Object.values(actual).join(' ')
    }
    assert.equal(args[1], 'compose')
    const path = args[args.indexOf('-f') + 1].slice(0, -'/private/compose.yaml'.length)
    const prior = path === old
    const action = args[args.indexOf('-f') + 2]
    const serviceImage = prior ? oldImage : image
    switch (action) {
      case 'config': {
        const service = {
          image: serviceImage, user: '1000:1000',
          ports: [{target: 8080, published: prior ? '18088' : '18080', protocol: 'tcp', host_ip: '127.0.0.1'}],
          environment: {
            SERVER_PORT: '8080', SPRING_PROFILES_ACTIVE: 'test', SPRING_CONFIG_LOCATION: 'file:/app/runtime.yml',
            RUOYI_PROFILE: '/home/ruoyi/uploads/public', XXL_JOB_LOGPATH: '/home/ruoyi/logs/xxl-job'
          },
          volumes: [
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
        case '-f': return files.has(path)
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
      assert.ok(args.every(value => typeof value === 'string' && !/[\r\n]/.test(value)))
      const last = args.at(-1)
      switch (args[0]) {
        case 'id': return options.uid ?? '1000'
        case 'ls': return [...files.keys()].find(path => path.startsWith(last + '/')) ?? ''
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
        case 'ln':
          assert.ok(!exists(last))
          links.set(last, args.at(-2))
          return ''
        case 'mv':
          if (last !== current) {
            const from = args.at(-2)
            if (from.endsWith('/dist')) {
              const site = last === config.webRoot ? 'pc' : 'h5'
              events.push('replace-' + site)
              if (options.fail === site || (site === 'h5' && options.fail === 'restore-pc')) throw new Error('替换失败')
              if (options.fail === 'foreign-link' && site === 'pc') links.set(config.h5Root, '/foreign')
              move(from, last)
              if (options.fail === site + '-reply') throw new Error('目录切换回执丢失')
            } else {
              if (from.endsWith('/previous') && last === config.webRoot && options.fail === 'restore-pc') {
                throw new Error('恢复失败')
              }
              move(from, last)
            }
            return ''
          }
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
          if (args.includes('-r')) {
            assert([config.webRoot, config.h5Root].some(path => last === path + '.jenkins-' + plan.id))
            for (const name of [...files.keys()]) if (name.startsWith(last + '/')) files.delete(name)
            for (const name of [...dirs]) if (name === last || name.startsWith(last + '/')) dirs.delete(name)
            return ''
          }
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

  return {dirs, files, links, events, transfers, commands, run: () => deploy(remote, plan)}
}

function assertClean(f, retained = false) {
  assert(!f.dirs.has(stage))
  assert(![...f.files.keys()].some(path => path.startsWith(stage + '/')))
  assert(!f.files.has(release + '/private/backend.tar'))
  assert.equal(f.dirs.has(lock), retained)
  if (!retained) assert(![...f.dirs].some(path => path.includes('.jenkins-' + plan.id)))
}

function assertDist(f, previous = false) {
  for (const [path, name] of [[config.webRoot, 'web'], [config.h5Root, 'h5']]) {
    assert(f.dirs.has(path))
    assert(!f.links.has(path))
    assert.equal(f.files.get(path + '/index.html').toString(), previous ? 'old-' + path : name + '/index.html')
    assert.equal(f.files.has(path + '/stale.js'), previous)
    assert.equal(f.files.has(path + '/version.json'), !previous)
  }
}

test('新机加载 Jenkins 应用镜像，仅传制品和部署元数据，Java 就绪后替换两个 dist', () => {
  const f = fixture()
  f.run()
  assert.deepEqual(f.events, ['extract', 'load', 'start-java', 'replace-pc', 'replace-h5', 'switch'])
  assert.equal(f.links.get(current), release)
  assertDist(f)
  assert.deepEqual(f.transfers, [lock + '/owner', stage + '/release.tar.gz',
    release + '/private/compose.env', release + '/private/manifest.json'])
  assert(!f.commands.some(args => ['sudo', 'sh', 'bash', 'node', 'python'].includes(args[0])))
  assertClean(f)
})

test('首次接管已有 dist 时彻底替换过期文件，保留上传和日志', () => {
  const f = fixture({existing: true})
  f.files.set(config.uploadRoot + '/data.jpg', Buffer.from('upload'))
  f.files.set(config.logRoot + '/log', Buffer.from('log'))
  f.run()
  assertDist(f)
  assert(f.files.has(config.uploadRoot + '/data.jpg') && f.files.has(config.logRoot + '/log'))
  assertClean(f)
})

test('回滚复用归档镜像，已停机的旧容器可替换，保留旧版清单', () => {
  const f = fixture({previous: true, previousState: {status: 'exited'}})
  f.run()
  assert.equal(f.links.get(current), release)
  assert.equal(JSON.parse(f.files.get(old + '/private/manifest.json')).imageId, oldManifest.imageId)
  assertDist(f)
  assertClean(f)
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

test('可替换空目录，拒绝非 dist 目录和异常软链', () => {
  const f = fixture()
  f.dirs.add(config.h5Root)
  f.files.set(config.h5Root + '/other', Buffer.from('unrelated'))
  assert.throws(f.run, /拒绝替换/)
  f.files.delete(config.h5Root + '/other')
  f.links.set(config.webRoot, '/foreign')
  assert.throws(f.run, /目录缺失或经过链接/)
  assert.equal(f.links.get(config.webRoot), '/foreign')
  f.links.delete(config.webRoot)
  f.run()
  assertDist(f)
})

for (const [title, options] of [
  ['发布账号为 root', {uid: '0'}],
  ['已有停止容器', {occupied: true}],
  ['没有上传路径写权限', {readOnly: config.uploadRoot}],
  ['静态目录的父目录不可写', {readOnly: '/var/www'}],
  ['上版镜像不存在', {previous: true, missing: oldImage}],
  ['旧容器归属异常', {previous: true, previousState: {project: 'foreign'}}],
  ['旧容器镜像不一致', {previous: true, previousState: {image}}],
  ['旧容器不唯一', {previous: true, multiple: true}],
  ['旧容器重启中', {previous: true, previousState: {status: 'restarting'}}],
  ['归档传输中断', {putFailure: 'release.tar.gz'}],
  ['归档权限过宽', {unsafe: stage + '/release.tar.gz'}],
  ['归档摘要异常', {tampered: stage + '/release.tar.gz'}]
]) {
  test(title + '时不解包、不启动容器', () => {
    const f = fixture(options)
    assert.throws(f.run)
    assert.deepEqual(f.events, [])
    assertClean(f)
  })
}

for (const [title, options] of [
  ['导入失败', {fail: 'load'}],
  ['导入后找不到镜像', {missing: image}],
  ['声明匿名卷', {volume: true}],
  ['镜像 ID 错误', {imageId: 'sha256:' + '9'.repeat(64)}],
  ['提交不一致', {revision: 'd'.repeat(40)}],
  ['跨环境', {profile: 'prod'}]
]) {
  test('镜像' + title + '时不替换原有文件或容器', () => {
    const f = fixture({...options, existing: true})
    assert.throws(f.run)
    assert.deepEqual(f.events, ['extract', 'load'])
    assertDist(f, true)
    assertClean(f)
  })
}

for (const [title, changeService] of [
  ['挂载类型', service => { service.volumes[0].type = 'volume' }],
  ['上传目录', service => { service.volumes[0].source = '/tmp' }],
  ['额外配置挂载', service => { service.volumes.push({type: 'bind', target: '/app/runtime.yml'}) }],
  ['宿主机端口', service => { service.ports[0].published = '1' }],
  ['监听地址', service => { service.ports[0].host_ip = '0.0.0.0' }],
  ['运行账号', service => { service.user = '0:0' }],
  ['Java 镜像', service => { service.image = oldImage }],
  ['环境配置', service => { service.environment.SPRING_PROFILES_ACTIVE = 'prod' }]
]) {
  test('实际 Compose ' + title + '与预期不符时中止并清理配置', () => {
    const f = fixture({changeService})
    assert.throws(f.run)
    assert.deepEqual(f.events, ['extract', 'load'])
    assertClean(f)
  })
}

test('首次启动失败停止容器，不创建静态目录', () => {
  const f = fixture({fail: 'start-java'})
  assert.throws(f.run, /启动失败/)
  assert.deepEqual(f.events, ['extract', 'load', 'start-java', 'stop-java'])
  assert(!f.dirs.has(config.webRoot) && !f.dirs.has(config.h5Root))
  assertClean(f)
})

for (const [title, options] of [
  ['候选容器重启', {state: {restarts: 1}}],
  ['容器实际镜像与导入版本不一致', {state: {imageId: oldManifest.imageId}}],
  ['运行用户异常', {state: {user: '0:0'}}],
  ['PC 替换失败', {fail: 'pc'}],
  ['H5 替换失败', {fail: 'h5'}],
  ['H5 替换回执丢失', {fail: 'h5-reply'}],
  ['切换 current 失败', {fail: 'switch'}],
  ['容器恢复失败', {fail: 'restore-java'}]
]) {
  test(title + '时恢复原有两个 dist 并尝试恢复旧容器', () => {
    const f = fixture({...options, previous: true})
    assert.throws(f.run)
    assert.equal(f.events.at(-1), 'restore-java')
    assert.equal(f.links.get(current), old)
    assertDist(f, true)
    assertClean(f, options.fail === 'restore-java')
  })
}

test('原目录恢复失败时保留文件备份与锁', () => {
  const f = fixture({previous: true, fail: 'restore-pc'})
  assert.throws(f.run, /恢复未完成/)
  assert(f.files.has(config.webRoot + '.jenkins-' + plan.id + '/previous/stale.js'))
  assertClean(f, true)
})

test('切换前目录被占用时回退 PC 并停止新容器，不删除他人入口', () => {
  const f = fixture({fail: 'foreign-link'})
  assert.throws(f.run, /被占用/)
  assert.equal(f.links.get(config.h5Root), '/foreign')
  assert(!f.dirs.has(config.webRoot))
  assert(!f.links.has(current))
  assert.equal(f.events.at(-1), 'stop-java')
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
  assertDist(f)
  assertClean(f)
})
