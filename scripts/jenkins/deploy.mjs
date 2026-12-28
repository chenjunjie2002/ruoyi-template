/** 只在 Jenkins 节点运行。远端每次调用一个系统命令，标准输入只传制品、配置和普通数据。 */
import {createHash} from 'node:crypto'
import {closeSync, openSync} from 'node:fs'
import {posix} from 'node:path'

function check(condition, message) {
  if (!condition) throw new Error(message)
}

function sha(bytes) {
  return createHash('sha256').update(bytes).digest('hex')
}

/** 对照 Compose 实际解析结果，阻止外部环境变量改变镜像、账号、端口或挂载。 */
function verifyService(rendered, path, image, port, user, config) {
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
    ['/app/runtime.yml', path + '/private/runtime.yml', true],
    ['/app/ruoyi-admin.jar', path + '/private/ruoyi-admin.jar', true],
    ['/home/ruoyi/uploads', config.uploadRoot, false],
    ['/home/ruoyi/logs', config.logRoot, false]
  ]
  check(service.volumes?.length === mounts.length && mounts.every(([target, source, readOnly]) =>
    service.volumes.some(entry => entry.type === 'bind' && entry.target === target && entry.source === source
      && Boolean(entry.read_only) === readOnly && !entry.bind?.create_host_path)), '宿主机挂载方式、目录或权限不一致')
}

/**
 * 新发布和历史回滚使用相同流程。自动恢复使用上一版运行快照，手动回滚使用本次受管配置。
 * @param {object} remote Jenkins 节点提供的 SSH 单命令与文件传输接口
 * @param {object} plan 已校验的站点、运行配置和归档
 * @param {object} nginx Jenkins 节点上的 Nginx 配置控制器
 */
export function deploy(remote, plan, nginx) {
  const {config, manifest, runtime, nginxConfig, bundle, composeSha, id} = plan
  const {target, webRoot, h5Root, uploadRoot, logRoot} = config
  check(['test', 'prod'].includes(target) && /^[a-f0-9]{32}$/.test(id)
    && new RegExp('^' + target + '-[0-9]{8}-[0-9]{6}-[1-9][0-9]*$').test(manifest.tag), '部署环境或版本号无效')
  check(runtime?.length && nginxConfig?.length, '缺少受管运行或站点配置')
  const root = config.root + '/' + target
  const current = root + '/current'
  const release = root + '/releases/' + manifest.tag + '-' + id
  const lock = root + '/.deploy.lock'
  const stage = root + '/.jenkins/' + id
  const sites = [[webRoot, current + '/web'], [h5Root, current + '/h5']]
  const created = []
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

  function checkSites(required = false) {
    for (const [path, destination] of sites) {
      directory(posix.dirname(path))
      if (required || exists(path)) check(link(path) === destination, '拒绝接管已有站点或异常链接 ' + path)
    }
  }

  function checkData() {
    for (const path of [uploadRoot, logRoot, uploadRoot + '/public', uploadRoot + '/public-private', logRoot + '/xxl-job']) {
      if (![uploadRoot, logRoot].includes(path) && !exists(path)) continue
      directory(path)
      check(['-r', '-w', '-x'].every(flag => test(flag, path)), '宿主机数据目录缺少权限 ' + path)
    }
  }

  function environment(path, image, port) {
    return ['JAVA_IMAGE=' + image, 'RUN_AS=' + user, 'PROFILE=' + target, 'HTTP_PORT=' + port,
      'APP_DIR=' + path + '/private', 'UPLOAD_ROOT=' + uploadRoot, 'LOG_ROOT=' + logRoot].join('\n')
  }

  function checkImage(image) {
    const volumes = JSON.parse(run(['docker', 'image', 'inspect', '--format', '{{json .Config.Volumes}}', image]))
    check(!volumes || Object.keys(volumes).length === 0, 'Java 镜像可能自动创建匿名卷')
  }

  function verifyVersion(path, old = false) {
    const privateDir = path + '/private/'
    files(['web/index.html', 'h5/index.html', 'web/version.json', 'h5/version.json', 'private/ruoyi-admin.jar',
      'private/compose.env', 'private/compose.yaml'].map(name => path + '/' + name))
    files([privateDir + 'runtime.yml', privateDir + 'nginx.conf'], true)
    checksums([[privateDir + 'compose.yaml', composeSha]])
    const snapshot = run(['cat', '--', privateDir + 'compose.env'])
    const image = old ? /^JAVA_IMAGE=(.*)$/m.exec(snapshot)?.[1] : config.image
    const port = old ? Number(/^HTTP_PORT=(\d+)$/m.exec(snapshot)?.[1]) : config.httpPort
    check(/^[a-z0-9][a-z0-9./:_-]*@sha256:[a-f0-9]{64}$/.test(image) && Number.isInteger(port)
      && port > 0 && port <= 65535 && snapshot === environment(path, image, port), '版本镜像或配置快照不一致')
    verifyService(JSON.parse(compose(path, 'config', '--format', 'json')), path, image, port, user, config)
    if (old) checkImage(image)
    return {path, image}
  }

  function state(container, image) {
    check(/^[a-f0-9]{12,64}$/.test(container), '未找到唯一后端容器')
    const format = '{{.State.Status}} {{.State.StartedAt}} {{.RestartCount}} {{.Config.Image}} {{.Config.User}} ' +
      '{{index .Config.Labels "com.docker.compose.project"}} {{index .Config.Labels "com.docker.compose.service"}}'
    const result = run(['docker', 'inspect', '--format', format, container])
    const [status, started, restarts, actual, account, owner, service] = result.split(' ')
    check(actual === image && account === user && owner === project && service === 'backend', '容器归属、镜像或账号不一致')
    return {status, started, restarts, result}
  }

  function previousVersion() {
    if (!exists(current)) {
      check(!run(['docker', 'ps', '-aq', '--filter', 'label=com.docker.compose.project=' + project]), '首次发布项目已被占用')
      return null
    }
    const path = link(current)
    check(path && posix.dirname(path) === root + '/releases', 'current 指向了其他目录')
    const old = verifyVersion(path, true)
    const container = compose(path, 'ps', '--all', '-q', 'backend')
    check(['running', 'exited'].includes(state(container, old.image).status), '原容器状态异常')
    return old
  }

  function start({path, image}) {
    compose(path, 'up', '--detach', '--force-recreate', '--no-build', '--pull', 'never')
    const deadline = Date.now() + 180000
    do {
      const container = compose(path, 'ps', '--status', 'running', '-q', 'backend')
      if (container) {
        const before = state(container, image)
        check(before.restarts === '0' && before.status === 'running', '后端启动期间发生重启或异常退出')
        const logs = compose(path, 'logs', '--no-color', '--since', before.started, 'backend')
        if (logs.includes('Started RuoYiApplication in ') && state(container, image).result === before.result) return
      }
      Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, 2000)
    } while (Date.now() < deadline)
    throw new Error('未看到本次 Spring 启动成功标记')
  }

  let previous, staged = false, installed = false, started = false, applied = false, switching = false
  let keepLock = false

  function upload() {
    const archive = stage + '/release.tar.gz'
    const fd = openSync(bundle, 'r')
    try {
      remote.put(archive, fd)
    } finally {
      closeSync(fd)
    }
    remote.put(stage + '/nginx.conf', nginxConfig)
    remote.put(stage + '/runtime.yml', runtime)
    const protectedFiles = [['nginx.conf', sha(nginxConfig)], ['runtime.yml', sha(runtime)]]
    files([archive, stage + '/nginx.conf', stage + '/runtime.yml'], true)
    checksums([[archive, manifest.sha256], ...protectedFiles.map(([name, sum]) => [stage + '/' + name, sum])])
    mkdir(release, '0700')
    const privateDir = release + '/private'
    mkdir(privateDir, '0700')
    run(['tar', '--no-same-owner', '--no-same-permissions', '-xzf', archive, '-C', release])
    run(['chmod', '0700', '--', privateDir])
    installed = true
    run(['install', '-m', '0600', '--', stage + '/runtime.yml', stage + '/nginx.conf', privateDir + '/'])
    checksums(protectedFiles.map(([name, sum]) => [privateDir + '/' + name, sum]))
    remote.put(privateDir + '/compose.env', Buffer.from(environment(release, config.image, config.httpPort) + '\n'))
    remote.put(privateDir + '/manifest.json', Buffer.from(JSON.stringify(manifest)))
    run(['chmod', '-R', 'a-x,u=rwX,go=rX', '--', release + '/web', release + '/h5'])
    run(['chmod', '0755', '--', release])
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
    if (applied) attempt(() => nginx.restore())
    if (started) attempt(() => previous ? start(previous) : compose(release, 'down'))
    for (const [path, destination] of created) {
      attempt(() => { if (link(path) === destination) run(['rm', '--', path]) })
    }
    // 恢复失败时原站点或容器可能仍引用候选配置，保留受限快照供人工确认。
    if (installed && !failures.length) attempt(() => {
      directory(release + '/private')
      run(['rm', '-f', '--', release + '/private/runtime.yml', release + '/private/nginx.conf'])
    })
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
    nginx.preflight()
    for (const [path, mode] of [[root + '/releases', '0755'], [root + '/.jenkins', '0700']]) {
      if (!exists(path)) mkdir(path, mode)
      directory(path)
    }
    previous = previousVersion()
    checkImage(config.image)
    mkdir(stage, '0700')
    staged = true
    const next = upload()
    for (const [path, destination] of sites) {
      if (link(path) !== null) continue
      run(['ln', '-sT', '--', destination, path])
      created.push([path, destination])
    }
    run(['ln', '-sT', '--', release, release + '/.next'])
    started = true
    start(next)
    applied = true
    nginx.apply()
    checkSites(true)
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
        run(['rm', '-f', '--', stage + '/runtime.yml', stage + '/nginx.conf', stage + '/release.tar.gz'])
        run(['rmdir', '--', stage])
      }
      if (!keepLock) {
        run(['rm', '--', lock + '/owner'])
        run(['rmdir', '--', lock])
      }
    } catch {
      console.warn('请人工核查本次临时目录与发布锁', stage, lock)
    }
  }
}
