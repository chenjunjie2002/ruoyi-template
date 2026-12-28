/** 只在 Jenkins 节点运行。远端每次调用一个系统命令，标准输入只传制品、配置和普通数据。 */
import {closeSync, openSync} from 'node:fs'
import {posix} from 'node:path'
import {imageName} from './image.mjs'

function check(condition, message) {
  if (!condition) throw new Error(message)
}

/** 对照 Compose 实际解析结果，阻止外部环境变量改变镜像、账号、端口或挂载。 */
function verifyService(rendered, image, port, user, config) {
  const service = rendered.services?.backend
  check(service && Object.keys(rendered.services).length === 1, 'Compose 服务不一致')
  check(service.image === image && service.user === user, 'Compose 镜像或账号不一致')
  const [endpoint] = service.ports || []
  check(service.ports?.length === 1 && endpoint.host_ip === '127.0.0.1' && endpoint.protocol === 'tcp'
    && Number(endpoint.target) === 8080 && Number(endpoint.published) === port, '容器监听地址或端口不一致')
  const env = {
    SERVER_PORT: '8080', SPRING_PROFILES_ACTIVE: config.target, SPRING_CONFIG_LOCATION: 'file:/app/runtime.yml',
    RUOYI_PROFILE: '/home/ruoyi/uploads/public', XXL_JOB_LOGPATH: '/home/ruoyi/logs/xxl-job'
  }
  check(Object.entries(env).every(([key, value]) => service.environment?.[key] === value), '应用环境或数据目录不一致')
  const mounts = [
    ['/home/ruoyi/uploads', config.uploadRoot, false],
    ['/home/ruoyi/logs', config.logRoot, false]
  ]
  check(service.volumes?.length === mounts.length && mounts.every(([target, source, readOnly]) =>
    service.volumes.some(entry => entry.type === 'bind' && entry.target === target && entry.source === source
      && Boolean(entry.read_only) === readOnly && !entry.bind?.create_host_path)), '宿主机挂载方式、目录或权限不一致')
}

/**
 * 新发布和历史回滚使用相同流程。应用配置随镜像切换，端口和宿主机目录由部署配置提供。
 * @param {object} remote Jenkins 节点提供的 SSH 单命令与文件传输接口
 * @param {object} plan 已校验的部署目录、镜像清单和归档
 */
export function deploy(remote, plan) {
  const {config, manifest, bundle, composeSha, id} = plan
  const {target, webRoot, h5Root, uploadRoot, logRoot} = config
  const image = imageName(target, manifest.tag)
  check(/^[a-f0-9]{32}$/.test(id) && /^sha256:[a-f0-9]{64}$/.test(manifest.imageId), '部署编号或镜像 ID 无效')
  const root = config.root + '/' + target
  const current = root + '/current'
  const release = root + '/releases/' + manifest.tag + '-' + id
  const lock = root + '/.deploy.lock'
  const stage = root + '/.jenkins/' + id
  const sites = [[webRoot, 'web'], [h5Root, 'h5']].map(([path, name]) => ({
    path, name, temp: path + '.jenkins-' + id
  }))
  const project = 'ruoyi-' + target
  const run = (args, options) => remote.run(args, options)
  const test = (flag, path) => remote.test(['test', flag, path])
  const exists = path => test('-e', path) || test('-L', path)
  const link = path => test('-L', path) ? run(['readlink', '--', path]) : null
  const uid = run(['id', '-u'])
  const user = uid + ':' + run(['id', '-g'])
  check(uid !== '0' && /^[0-9]+:[0-9]+$/.test(user), '需要非 root 发布账号')
  const mkdir = (path, mode) => run(['mkdir', '-m', mode, '--', path])
  const compose = (path, ...args) => run(['docker', 'compose', '--project-name', project,
    '--env-file', path + '/private/compose.env', '-f', path + '/private/compose.yaml', ...args],
    {timeout: ['up', 'down'].includes(args[0]) ? 180000 : 30000})

  function directory(path) {
    check(test('-d', path) && run(['realpath', '-e', '--', path]) === path, '目录缺失或经过链接 ' + path)
  }

  function files(paths, privateOnly = false) {
    check(run(['realpath', '-e', '--', ...paths]) === paths.join('\n'), '发布文件路径含链接')
    const stats = run(['stat', '-c', '%f:%u:%h:%s', '--', ...paths]).split('\n')
    check(stats.length === paths.length && stats.every(row => {
      const [mode, owner, links, size] = row.split(':')
      const bits = Number.parseInt(mode, 16)
      return (bits & 0xf000) === 0x8000 && Number(size) > 0 && (!privateOnly ||
        (owner === uid && links === '1' && (bits & 0xfff) === 0o600))
    }), '缺少普通文件或配置权限异常')
  }

  function checksums(entries) {
    const actual = run(['sha256sum', '--', ...entries.map(([path]) => path)]).split('\n')
    check(entries.every(([, digest], i) => actual[i]?.slice(0, 64) === digest), '部署文件 SHA256 校验失败')
  }

  // 目标是两个普通 dist 目录。先将新文件放到各自的同级临时目录，避免跨文件系统移动半成品。
  function checkSites() {
    for (const site of sites) {
      const parent = posix.dirname(site.path)
      directory(parent)
      check(test('-w', parent), '静态目录的父目录不可写 ' + parent)
      site.existed = exists(site.path)
      if (site.existed) {
        directory(site.path)
        check(test('-f', site.path + '/index.html') || !run(['ls', '-A', '--', site.path]),
          '拒绝替换非空且没有 index.html 的目录 ' + site.path)
      }
    }
  }

  const move = (from, to) => run(['mv', '-T', '--', from, to], {timeout: 300000})

  function prepareDist(site) {
    mkdir(site.temp, '0700')
    site.prepared = true
    move(release + '/' + site.name, site.temp + '/dist')
    files([site.temp + '/dist/index.html', site.temp + '/dist/version.json'])
  }

  function replaceDist(site) {
    if (site.existed) directory(site.path)
    else check(!exists(site.path), '静态目录已被占用 ' + site.path)
    site.changing = true
    if (site.existed) move(site.path, site.temp + '/previous')
    move(site.temp + '/dist', site.path)
  }

  function restoreDist(site) {
    // SSH 回执可能丢失，依据两个目录的实际位置恢复。
    if (!exists(site.temp + '/dist')) {
      directory(site.path)
      move(site.path, site.temp + '/dist')
    }
    if (site.existed && exists(site.temp + '/previous')) {
      check(!exists(site.path), '静态目录被占用，保留旧文件 ' + site.path)
      move(site.temp + '/previous', site.path)
    }
  }

  function checkData() {
    for (const path of [uploadRoot, logRoot, uploadRoot + '/public', uploadRoot + '/public-private', logRoot + '/xxl-job']) {
      if (![uploadRoot, logRoot].includes(path) && !exists(path)) continue
      directory(path)
      check(['-r', '-w', '-x'].every(flag => test(flag, path)), '宿主机数据目录缺少权限 ' + path)
    }
  }

  function environment(name, port) {
    return ['BACKEND_IMAGE=' + name, 'RUN_AS=' + user, 'PROFILE=' + target, 'HTTP_PORT=' + port,
      'UPLOAD_ROOT=' + uploadRoot, 'LOG_ROOT=' + logRoot].join('\n')
  }

  function verifyVersion(path) {
    const privateDir = path + '/private/'
    files([privateDir + 'manifest.json', privateDir + 'compose.env'], true)
    checksums([[privateDir + 'compose.yaml', composeSha]])
    const saved = JSON.parse(run(['cat', '--', privateDir + 'manifest.json']))
    const name = imageName(target, saved.tag)
    const snapshot = run(['cat', '--', privateDir + 'compose.env'])
    const port = Number(/^HTTP_PORT=(\d+)$/m.exec(snapshot)?.[1])
    check(Number.isInteger(port) && port > 0 && port <= 65535 && snapshot === environment(name, port),
      '版本运行参数不一致')
    if (path === release) {
      check(name === image && saved.imageId === manifest.imageId && saved.revision === manifest.revision
        && port === config.httpPort, '新版本与发布清单不一致')
    }
    const [loaded] = JSON.parse(run(['docker', 'image', 'inspect', name]))
    const labels = loaded.Config.Labels
    check(/^sha256:[0-9a-f]{64}$/.test(loaded.Id) && loaded.Id === saved.imageId
      && labels?.['org.opencontainers.image.revision'] === saved.revision
      && labels?.['ruoyi.environment'] === target, '应用镜像 ID、提交或环境不一致')
    check(!Object.keys(loaded.Config.Volumes ?? {}).length, '应用镜像禁止声明匿名卷')
    verifyService(JSON.parse(compose(path, 'config', '--format', 'json')), name, port, user, config)
    return {path, image: name, imageId: loaded.Id}
  }

  function state(container, version) {
    check(/^[a-f0-9]{12,64}$/.test(container), '未找到唯一后端容器')
    const format = '{{.State.Status}} {{.State.StartedAt}} {{.RestartCount}} {{.Config.Image}} {{.Config.User}} ' +
      '{{index .Config.Labels "com.docker.compose.project"}} {{index .Config.Labels "com.docker.compose.service"}} {{.Image}}'
    const result = run(['docker', 'inspect', '--format', format, container])
    const [status, started, restarts, actual, account, owner, service, imageId] = result.split(' ')
    check(actual === version.image && imageId === version.imageId && account === user && owner === project
      && service === 'backend', '容器归属、镜像或账号不一致')
    return {status, started, restarts, result}
  }

  function previousVersion() {
    if (!exists(current)) {
      check(!run(['docker', 'ps', '-aq', '--filter', 'label=com.docker.compose.project=' + project]), '首次发布项目已被占用')
      return null
    }
    const path = link(current)
    check(path && posix.dirname(path) === root + '/releases', 'current 指向了其他目录')
    const old = verifyVersion(path)
    const container = compose(path, 'ps', '--all', '-q', 'backend')
    check(['running', 'exited'].includes(state(container, old).status), '原容器状态异常')
    return old
  }

  function start(version) {
    const {path} = version
    compose(path, 'up', '--detach', '--force-recreate', '--no-build', '--pull', 'never')
    const deadline = Date.now() + 180000
    do {
      const container = compose(path, 'ps', '--status', 'running', '-q', 'backend')
      if (container) {
        const before = state(container, version)
        check(before.restarts === '0' && before.status === 'running', '后端启动期间发生重启或异常退出')
        const logs = compose(path, 'logs', '--no-color', '--since', before.started, 'backend')
        if (logs.includes('Started RuoYiApplication in ') && state(container, version).result === before.result) return
      }
      Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, 2000)
    } while (Date.now() < deadline)
    throw new Error('未看到本次 Spring 启动成功标记')
  }

  let previous, staged = false, started = false, switching = false
  let keepLock = false

  function upload() {
    const archive = stage + '/release.tar.gz'
    const fd = openSync(bundle, 'r')
    try {
      remote.put(archive, fd)
    } finally {
      closeSync(fd)
    }
    files([archive], true)
    checksums([[archive, manifest.sha256]])
    mkdir(release, '0700')
    const privateDir = release + '/private'
    mkdir(privateDir, '0700')
    run(['tar', '--no-same-owner', '--no-same-permissions', '-xzf', archive, '-C', release], {timeout: 300000})
    run(['chmod', '0700', '--', privateDir])
    run(['chmod', '-R', 'a-x,u=rwX,go=rX', '--', release + '/web', release + '/h5'])
    remote.put(privateDir + '/compose.env', Buffer.from(environment(image, config.httpPort) + '\n'))
    remote.put(privateDir + '/manifest.json', Buffer.from(JSON.stringify(manifest)))
    const tar = privateDir + '/backend.tar'
    run(['docker', 'image', 'load', '--input', tar], {timeout: 600000})
    return verifyVersion(release)
  }

  function recover(error) {
    const failures = []
    function attempt(action) {
      try { action() } catch (failure) { failures.push(failure) }
    }
    if (switching) {
      try {
        if (link(current) === release) return
      } catch (unknown) {
        keepLock = true
        throw new AggregateError([error, unknown], '无法确认 current，保留发布锁及运行快照，请核查目标机')
      }
    }
    for (const site of sites.slice().reverse()) {
      if (site.changing) attempt(() => restoreDist(site))
    }
    if (started) attempt(() => previous ? start(previous) : compose(release, 'down'))
    if (failures.length) {
      keepLock = true
      throw new AggregateError([error, ...failures], '恢复未完成，保留发布锁和配置快照，请核查站点及容器')
    }
    throw error
  }

  directory(root)
  mkdir(lock, '0700')
  try {
    remote.put(lock + '/owner', Buffer.from(id))
    checkData()
    checkSites()
    for (const [path, mode] of [[root + '/releases', '0755'], [root + '/.jenkins', '0700']]) {
      if (!exists(path)) mkdir(path, mode)
      directory(path)
    }
    previous = previousVersion()
    if (previous?.image === image) check(previous.imageId === manifest.imageId, '当前标签已被其他镜像占用')
    mkdir(stage, '0700')
    staged = true
    const next = upload()
    for (const site of sites) prepareDist(site)
    run(['ln', '-sT', '--', release, release + '/.next'])
    started = true
    start(next)
    for (const site of sites) replaceDist(site)
    switching = true
    run(['mv', '-Tf', '--', release + '/.next', current])
  } catch (error) {
    recover(error)
  } finally {
    try {
      directory(lock)
      check(run(['cat', '--', lock + '/owner']) === id, '发布锁已更换')
      if (staged) {
        directory(stage)
        run(['rm', '-f', '--', stage + '/release.tar.gz'])
        if (exists(release + '/private/backend.tar')) {
          directory(release + '/private')
          run(['rm', '-f', '--', release + '/private/backend.tar'])
        }
        run(['rmdir', '--', stage])
      }
      if (!keepLock) {
        for (const site of sites) {
          if (!site.prepared) continue
          directory(site.temp)
          run(['rm', '-r', '--one-file-system', '--', site.temp], {timeout: 300000})
        }
        run(['rm', '--', lock + '/owner'])
        run(['rmdir', '--', lock])
      }
    } catch {
      console.warn('请人工核查本次临时目录与发布锁', stage, lock)
    }
  }
}
