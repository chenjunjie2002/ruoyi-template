/** Jenkins 在一次性源码副本内执行 Maven 单测及打包，两个环境共用同一把仓库文件锁。 */
import {execFileSync} from 'node:child_process'
import {copyFileSync, cpSync, mkdirSync, mkdtempSync, readFileSync, realpathSync, rmSync, statSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {basename, dirname, isAbsolute, join, parse, resolve, sep} from 'node:path'
import {extract} from 'tar'

const suites = [
  'ApiContractTest', 'ExcelContractTest', 'FileStorageTest', 'HolidayServiceTest',
  'OperLogContextTest', 'ConsoleColorConverterTest', 'SysUserOnlineServiceTest', 'AccountServiceTest',
  'ManagementServiceTest', 'MonitoringServiceTest', 'ResourceServiceTest'
]
const scheduled = 'linksScheduledFeignCallsAndRestoresTheExecutorThread'
const selection = [...suites, '!*IntegrationTest', '!*IT', '!OperLogContextTest#' + scheduled].join(',')
const config = /(?:^|\/)application[^/]*\.(?:ya?ml|properties)$/i

/** Maven 仓库必须位于工作区之外，不能选择文件系统根或顶级目录。 */
function checkRepository(path, root) {
  const folder = resolve(path || '.')
  if (!path || !isAbsolute(path) || dirname(folder) === parse(folder).root
      || folder === root || folder.startsWith(root + sep)) {
    throw new Error('MAVEN_REPO 需要工作区外的专用绝对路径')
  }
}

/**
 * 仅导出当前提交的 server，排除全部 Spring 环境配置。构建至 package，不写入项目快照。
 * @param {string} mavenRepo 两个环境共用的本地 Maven 仓库
 * @param {string} root 仓库根目录
 * @param {typeof execFileSync} run 构建命令执行器
 */
export function packageBackend(mavenRepo, root = process.cwd(), run = execFileSync) {
  root = realpathSync(root)
  checkRepository(mavenRepo, root)
  mkdirSync(mavenRepo, {recursive: true})
  const repository = realpathSync(mavenRepo)
  checkRepository(repository, root)
  const base = realpathSync(tmpdir())
  const work = mkdtempSync(join(base, 'ruoyi-maven-'))
  try {
    const archive = join(work, 'server.tar')
    run('git', ['archive', '--format=tar', '--output=' + archive, 'HEAD', '--', 'server'], {cwd: root, stdio: 'inherit'})
    extract({sync: true, file: archive, cwd: work, strict: true, filter: name => !config.test(name)})
    const server = join(work, 'server')
    run('flock', [
      '--wait', '1800', join(repository, '.ruoyi.lock'), 'mvn', '-B', '-ntp', '-f', join(server, 'pom.xml'),
      '-Dmaven.repo.local=' + repository, '-Dtest=' + selection, '-Dsurefire.failIfNoSpecifiedTests=false',
      '-DskipITs=true', '-Dxxl.job.enabled=false', 'clean', 'package'
    ], {cwd: server, stdio: 'inherit'})

    const target = join(server, 'ruoyi-admin/target')
    const reports = join(target, 'surefire-reports')
    for (const suite of suites) {
      const xml = readFileSync(join(reports, 'TEST-com.ruoyi.' + suite + '.xml'), 'utf8')
      if (!/<testcase\s/.test(xml) || xml.includes('name="' + scheduled + '"')) {
        throw new Error(suite + ' 单测报告为空或包含定时任务')
      }
    }
    const jar = 'ruoyi-admin.jar'
    if (!statSync(join(target, jar)).size) throw new Error('后端 JAR 为空')
    const output = join(root, 'server/ruoyi-admin/target')
    mkdirSync(output, {recursive: true})
    copyFileSync(join(target, jar), join(output, jar))
    cpSync(reports, join(output, 'surefire-reports'), {recursive: true})
  } finally {
    if (dirname(realpathSync(work)) !== base || !basename(work).startsWith('ruoyi-maven-')) {
      throw new Error('Maven 临时目录发生变化，已阻止清理')
    }
    rmSync(work, {recursive: true, force: true, maxRetries: 4})
  }
}

if (import.meta.main) packageBackend(process.env.MAVEN_REPO)
