/** Jenkins 只通过 SSH 调用单个系统命令，命令行与文件数据分离。 */
import {spawnSync} from 'node:child_process'
import {existsSync, mkdtempSync, rmSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {join, posix} from 'node:path'

const systemCommands = new Set(['test', 'id', 'stat', 'realpath', 'readlink', 'mkdir', 'install', 'dd',
  'chmod', 'sha256sum', 'tar', 'ln', 'mv', 'rm', 'rmdir', 'cat', 'docker', 'sudo'])
const allowedFiles = new Set(['owner', 'release.tar.gz', 'runtime.yml', 'nginx.conf', 'compose.env', 'manifest.json'])

function quote(value) {
  if (typeof value !== 'string' || /[\r\n\0]/.test(value)) throw new Error('SSH 命令参数无效')
  return "'" + value.replaceAll("'", "'\\''") + "'"
}

export function ssh(config, knownHosts, execute = spawnSync) {
  if (!knownHosts || /[\r\n"%]/.test(knownHosts)) throw new Error('SSH 主机公钥文件路径不合法')
  // 每次部署独立的控制连接，减少逐命令重新认证开销。仅复用到同一目标机的会话。
  const dir = mkdtempSync(join(tmpdir(), 'ruoyi-ssh-'))
  const socket = join(dir, 'connection')
  const destination = config.user + '@' + config.host
  const args = ['-T', '-F', '/dev/null', '-p', String(config.port), '-o', 'IdentityFile=none',
    '-o', 'PreferredAuthentications=publickey', '-o', 'BatchMode=yes', '-o', 'StrictHostKeyChecking=yes',
    '-o', 'UserKnownHostsFile="' + knownHosts + '"', '-o', 'ConnectTimeout=15', '-o', 'ControlMaster=auto',
    '-o', 'ControlPersist=30', '-S', socket, destination]

  function call(argv, {timeout = 30000} = {}, data, predicate = false) {
    if (!systemCommands.has(argv[0])) throw new Error('不允许该远端命令')
    if (argv[0] === 'sudo') {
      const entry = config.root + '/' + config.target + '/nginx-active.conf'
      const site = '/etc/nginx/conf.d/ruoyi-' + config.target + '.conf'
      const allowed = [['nginx', '-t'], ['nginx', '-s', 'reload'], ['ln', '-sT', '--', entry, site], ['rm', '--', site]]
      if (argv[1] !== '-n' || !allowed.some(parts => parts.length + 2 === argv.length &&
          parts.every((part, i) => argv[i + 2] === part))) throw new Error('禁止非站点管理的提权请求')
    }
    const command = argv.map(quote).join(' ')
    const fd = typeof data === 'number'
    const result = execute('ssh', [...args, command], {
      timeout, encoding: 'utf8', maxBuffer: 16 * 1024 * 1024,
      input: fd ? undefined : data, stdio: [fd ? data : 'pipe', 'pipe', 'pipe']
    })
    if (result.error || (result.status !== 0 && !(predicate && result.status === 1))) {
      // 输出中可能包含日志或应用参数，只报告固定命令名和退出状态。
      const code = result.error?.code ?? result.status ?? result.signal
      const error = new Error('SSH ' + argv[0] + ' 执行失败，状态 ' + code)
      error.code = code
      throw error
    }
    return predicate ? result.status === 0 : result.stdout.replace(/\r?\n$/, '')
  }

  return {
    run: (argv, options) => call(argv, options),
    test: argv => call(argv, {}, undefined, true),
    put(path, data) {
      if (!allowedFiles.has(posix.basename(path)) || !path.startsWith(config.root + '/' + config.target + '/')
        || posix.normalize(path) !== path || (!Buffer.isBuffer(data) && !Number.isInteger(data))) {
        throw new Error('禁止发送未授权文件')
      }
      // 临时目录和新版本 private 目录只属于本次部署。先建 0600 文件，再写入标准输入。
      call(['install', '-m', '0600', '--', '/dev/null', path])
      call(['dd', 'of=' + path, 'bs=1M', 'oflag=nofollow', 'conv=nocreat', 'status=none'], {timeout: 900000}, data)
    },
    close() {
      if (existsSync(socket)) {
        execute('ssh', ['-F', '/dev/null', '-S', socket, '-O', 'exit', destination], {timeout: 5000, stdio: 'ignore'})
      }
      rmSync(dir, {recursive: true, force: true})
    }
  }
}
