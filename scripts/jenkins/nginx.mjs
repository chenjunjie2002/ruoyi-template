/** 仅在 Jenkins 节点管理本环境的 Nginx 入口。站点文件由 deploy.mjs 核验后随版本保留。 */
import {posix} from 'node:path'

function check(valid, message) {
  if (!valid) throw new Error(message)
}

/**
 * 由部署流程持有跨环境发布锁，先预检，应用候选站点，失败时显式调用 restore。
 * @param {object} remote 逐参数转义的 SSH 单命令接口
 * @param {object} plan 已校验的发布路径、环境和版本
 */
export function nginxSite(remote, {config, manifest, id}) {
  const {target} = config
  check(['test', 'prod'].includes(target), 'Nginx 目标环境无效')
  const root = config.root + '/' + target
  const current = root + '/current'
  const releases = root + '/releases'
  const release = releases + '/' + manifest.tag + '-' + id
  check(posix.isAbsolute(root) && posix.normalize(release) === release && posix.dirname(release) === releases,
    'Nginx 候选版本路径异常')
  const candidate = release + '/private/nginx.conf'
  const entry = root + '/nginx-active.conf'
  const directory = '/etc/nginx/conf.d'
  const site = directory + '/ruoyi-' + target + '.conf'
  const run = (...args) => remote.run(args, {timeout: 30000})
  const test = (flag, path) => remote.test(['test', flag, path])
  const exists = path => test('-e', path) || test('-L', path)
  const link = path => test('-L', path) ? run('readlink', '--', path) : null
  let previous
  let attempted = false

  function preflight() {
    check(test('-d', directory) && test('-x', directory) && run('realpath', '-e', '--', directory) === directory,
      'Nginx conf.d 目录缺失、不可访问或经过链接')
    const path = link(current)
    if (path === null) {
      check(!exists(current) && !exists(entry) && !exists(site), '首次发布拒绝接管已有版本或 Nginx 入口')
    } else {
      check(posix.dirname(path) === releases && path !== release && run('realpath', '-e', '--', current) === path,
        'Nginx 当前版本路径异常')
      check(link(site) === entry && link(entry) === path + '/private/nginx.conf', 'Nginx 入口与当前版本不一致')
    }
    check(previous === undefined || previous === path, '预检后当前版本已变化')
    previous = path
  }

  function reload() {
    run('sudo', '-n', 'nginx', '-t')
    run('sudo', '-n', 'nginx', '-s', 'reload')
  }

  function checkFile(path) {
    // nginx 由特权账号读取配置，在切换前再次确认文件未被替换或放宽权限。
    const uid = run('id', '-u')
    check(uid !== '0' && run('realpath', '-e', '--', path) === path && test('-f', path)
      && run('stat', '-c', '%a:%u:%h', '--', path) === '600:' + uid + ':1', 'Nginx 站点文件路径、属主或权限异常')
  }

  function swap(from, to, name) {
    const next = release + '/' + name
    run('ln', '-sT', '--', to, next)
    check(link(entry) === from, 'Nginx 入口已被替换')
    run('mv', '-Tf', '--', next, entry)
  }

  function apply() {
    // Java 启动期间站点和 current 可能被人工修改，在任何写操作前复核。
    preflight()
    checkFile(candidate)
    attempted = true
    if (previous) {
      swap(previous + '/private/nginx.conf', candidate, '.nginx-next')
    } else {
      // 首发不覆盖占位文件，只有写入 conf.d 时才提升权限。
      run('ln', '-sT', '--', candidate, entry)
      run('sudo', '-n', 'ln', '-sT', '--', entry, site)
    }
    check(link(site) === entry && link(entry) === candidate, 'Nginx 候选站点链接异常')
    reload()
  }

  function restore() {
    if (!attempted) return
    const active = link(entry)
    const prior = previous ? previous + '/private/nginx.conf' : null
    // SSH 回执可能丢失。按实际指向决定是否需要撤销，不覆盖人工接管的路径。
    if (active === prior && (prior || !exists(entry))) return
    check(active === candidate, 'Nginx 入口已被替换，需要人工核查')
    if (previous) {
      checkFile(prior)
      swap(candidate, prior, '.nginx-restore')
      check(link(site) === entry, 'Nginx 站点链接已被替换，需要人工核查')
    } else {
      const installed = link(site) === entry
      if (installed) run('sudo', '-n', 'rm', '--', site)
      check(link(entry) === candidate, 'Nginx 入口已被替换，需要人工核查')
      run('rm', '--', entry)
      check(!exists(site), 'Nginx 站点已被替换，需要人工核查')
      if (!installed) return
    }
    reload()
  }

  return {preflight, apply, restore}
}
