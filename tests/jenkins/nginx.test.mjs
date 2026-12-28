/** 纯内存模拟站点目录与 SSH 命令。没有真实文件写入、sudo、Nginx 或网络请求。 */
import assert from 'node:assert/strict'
import {test} from 'node:test'
import {nginxSite} from '../../scripts/jenkins/nginx.mjs'

const directory = '/etc/nginx/conf.d'

function fixture({previous = false, target = 'test', fail} = {}) {
  const plan = {config: {target, root: '/srv/ruoyi'}, manifest: {tag: target + '-20261228-110000-1'}, id: 'e'.repeat(32)}
  const root = plan.config.root + '/' + target
  const current = root + '/current'
  const old = root + '/releases/old'
  const release = root + '/releases/' + plan.manifest.tag + '-' + plan.id
  const prior = old + '/private/nginx.conf'
  const candidate = release + '/private/nginx.conf'
  const entry = root + '/nginx-active.conf'
  const site = directory + '/ruoyi-' + target + '.conf'
  const dirs = new Set([directory, release])
  const files = new Map([[candidate, 'new'], ['/foreign', 'external']])
  const links = new Map()
  const events = []
  const unsafe = new Set()
  const permissions = new Map()
  if (previous) {
    dirs.add(old)
    files.set(prior, 'old')
    links.set(current, old)
    links.set(entry, prior)
    links.set(site, entry)
  }
  function resolve(path) {
    for (let i = 0; i < 4 && links.has(path); i++) path = links.get(path)
    return path
  }
  const exists = path => files.has(path) || dirs.has(path)
  function event(name) {
    events.push(name)
    if (fail === name) throw Object.assign(new Error('模拟失败 ' + name), {code: 1})
  }

  const remote = {
    test([command, flag, path]) {
      assert.equal(command, 'test')
      switch (flag) {
        case '-d': return dirs.has(resolve(path))
        case '-f': return files.has(resolve(path))
        case '-x': return !unsafe.has(path)
        case '-e': return exists(resolve(path))
        case '-L': return links.has(path)
        default: assert.fail(flag)
      }
    },
    run(args, {timeout}) {
      assert.equal(timeout, 30000)
      assert.ok(args.every(value => typeof value === 'string' && !/[;\r\n|]/.test(value)))
      const last = args.at(-1)
      const from = args.at(-2)
      switch (args[0]) {
        case 'realpath': {
          const path = resolve(last)
          if (!exists(path)) throw new Error('目标已消失')
          return path
        }
        case 'readlink': return links.get(last)
        case 'id': return '1000'
        case 'stat':
          assert.deepEqual(args.slice(1, 4), ['-c', '%a:%u:%h', '--'])
          return permissions.get(last) ?? '600:1000:1'
        case 'ln':
          assert.deepEqual(args.slice(1, 3), ['-sT', '--'])
          assert.ok(!links.has(last) && !exists(last))
          links.set(last, from)
          return ''
        case 'mv':
          assert.deepEqual(args.slice(1, 3), ['-Tf', '--'])
          assert.equal(last, entry)
          assert.ok(links.has(from))
          links.set(last, links.get(from))
          links.delete(from)
          if (fail === 'lost-switch' && links.get(last) === candidate) event('lost-switch')
          return ''
        case 'rm':
          assert.deepEqual(args, ['rm', '--', entry])
          assert.equal(links.get(entry), candidate)
          links.delete(entry)
          return ''
        case 'sudo': {
          assert.equal(args[1], '-n')
          if (args[2] === 'ln') {
            assert.deepEqual(args.slice(3), ['-sT', '--', entry, site])
            event('install')
            assert.ok(!links.has(site) && !exists(site))
            links.set(site, entry)
            if (fail === 'lost-install') event('lost-install')
          } else if (args[2] === 'rm') {
            assert.deepEqual(args.slice(3), ['--', site])
            assert.equal(links.get(site), entry)
            event('remove')
            links.delete(site)
          } else {
            const check = args[3] === '-t'
            assert.deepEqual(args.slice(2), check ? ['nginx', '-t'] : ['nginx', '-s', 'reload'])
            event((check ? 'check-' : 'reload-') + (files.get(resolve(site)) ?? 'empty'))
          }
          return ''
        }
        default: assert.fail('非预期的远程命令 ' + args[0])
      }
    }
  }
  return {control: nginxSite(remote, plan), events, links, dirs, files, unsafe, permissions,
    current, site, entry, prior, candidate}
}

test('首次发布只创建本环境的两层链接，语法检查通过后重载', () => {
  for (const target of ['test', 'prod']) {
    const f = fixture({target})
    f.control.preflight()
    assert.deepEqual(f.events, [])
    f.control.apply()
    assert.equal(f.links.get(f.site), f.entry)
    assert.equal(f.links.get(f.entry), f.candidate)
    assert.deepEqual(f.events, ['install', 'check-new', 'reload-new'])
  }
})

test('已有站点仅切换内部链接，外部入口、旧快照和 current 保持不变', () => {
  const f = fixture({previous: true})
  const old = f.links.get(f.current)
  f.control.preflight()
  f.control.apply()
  assert.equal(f.links.get(f.site), f.entry)
  assert.equal(f.links.get(f.entry), f.candidate)
  assert.equal(f.links.get(f.current), old)
  assert.equal(f.files.get(f.prior), 'old')
  assert.deepEqual(f.events, ['check-new', 'reload-new'])
})

test('首次发布拒绝接管普通文件、已有链接和悬空链接', () => {
  for (const key of ['entry', 'site', 'current']) {
    for (const value of ['file', '/foreign', '/missing']) {
      const f = fixture()
      const tree = value === 'file' ? f.files : f.links
      tree.set(f[key], value)
      assert.throws(f.control.preflight)
      f.control.restore()
      assert.equal(tree.get(f[key]), value)
      assert.deepEqual(f.events, [])
    }
  }
})

test('缺失、重定向或不可访问的 conf.d 目录阻止发布', () => {
  for (const mode of ['missing', 'symlink', 'denied']) {
    const f = fixture()
    if (mode === 'missing') f.dirs.delete(directory)
    if (mode === 'symlink') {
      f.dirs.add('/another')
      f.links.set(directory, '/another')
    }
    if (mode === 'denied') f.unsafe.add(directory)
    assert.throws(f.control.preflight, /conf.d/)
    assert.deepEqual(f.events, [])
  }
})

test('预检后再被替换的 current 或入口会在实际切换前被发现', () => {
  for (const key of ['site', 'entry', 'current']) {
    for (const path of [undefined, '/foreign']) {
      const f = fixture({previous: true})
      f.control.preflight()
      if (path) f.links.set(f[key], path)
      else f.links.delete(f[key])
      assert.throws(f.control.apply)
      f.control.restore()
      assert.equal(f.links.get(f[key]), path)
      assert.deepEqual(f.events, [])
    }
  }
})

test('不接受软链、权限异常的候选文件或被替换的回滚文件', () => {
  for (const key of ['candidate', 'prior']) {
    for (const mode of ['link', '644:1000:1', '600:2000:1', '600:1000:2']) {
      const f = fixture({previous: true})
      if (key === 'prior') f.control.apply()
      if (mode === 'link') f.links.set(f[key], '/foreign')
      else f.permissions.set(f[key], mode)
      assert.throws(key === 'prior' ? f.control.restore : f.control.apply, /权限异常/)
      assert.equal(f.links.get(f.entry), key === 'prior' ? f.candidate : f.prior)
    }
  }
})

test('首次安装或重载失败以及 SSH 回执丢失时仅撤销新建入口', () => {
  for (const fail of ['install', 'lost-install', 'check-new', 'reload-new', 'later']) {
    const f = fixture({fail})
    if (fail === 'later') f.control.apply()
    else assert.throws(f.control.apply, /模拟失败/)
    f.control.restore()
    assert.equal(f.links.has(f.entry), false)
    assert.equal(f.links.has(f.site), false)
    assert.equal(f.events.includes('remove'), fail !== 'install')
    if (fail === 'check-new') assert.equal(f.events.includes('reload-new'), false)
    const before = [...f.events]
    f.control.restore()
    assert.deepEqual(f.events, before)
  }
})

test('升级失败或前端切换失败时先恢复旧配置再检查、重载', () => {
  for (const fail of ['lost-switch', 'check-new', 'reload-new', 'later']) {
    const f = fixture({previous: true, fail})
    if (fail === 'later') f.control.apply()
    else assert.throws(f.control.apply, /模拟失败/)
    f.control.restore()
    assert.deepEqual(f.events.slice(-2), ['check-old', 'reload-old'])
    assert.equal(f.events.includes('remove'), false)
    if (fail === 'check-new') assert.equal(f.events.includes('reload-new'), false)
    assert.equal(f.links.get(f.entry), f.prior)
    assert.equal(f.links.get(f.site), f.entry)
  }
})

test('恢复期间重载失败时保留旧配置并向部署流程报错', () => {
  const f = fixture({previous: true, fail: 'reload-old'})
  f.control.apply()
  assert.throws(f.control.restore, /reload-old/)
  assert.equal(f.links.get(f.entry), f.prior)
  assert.equal(f.links.get(f.site), f.entry)
})

test('管理员接管链接后恢复操作保留人工修改并报告异常', () => {
  for (const previous of [true, false]) {
    for (const key of ['entry', 'site']) {
      const f = fixture({previous})
      f.control.apply()
      f.links.set(f[key], '/foreign')
      assert.throws(f.control.restore, /人工核查/)
      assert.equal(f.links.get(f[key]), '/foreign')
      assert.equal(f.events.includes('remove'), false)
      assert.equal(f.files.get('/foreign'), 'external')
    }
  }
})
