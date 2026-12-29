/** 模拟 Git 导出和 Maven 命令，只在临时目录验证打包、本地仓库锁与报告检查。 */
import assert from 'node:assert/strict'
import {existsSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, realpathSync, rmSync, writeFileSync} from 'node:fs'
import {createRequire} from 'node:module'
import {tmpdir} from 'node:os'
import {basename, dirname, join, parse} from 'node:path'
import {test} from 'node:test'
import {packageBackend} from '../../scripts/jenkins/package.mjs'

const {create} = createRequire(new URL('../../scripts/jenkins/package.json', import.meta.url))('tar')
const suites = ['ApiContractTest', 'ExcelContractTest', 'FileStorageTest', 'HolidayServiceTest',
  'OperLogContextTest', 'ConsoleColorConverterTest', 'SysUserOnlineServiceTest', 'AccountServiceTest',
  'ManagementServiceTest', 'MonitoringServiceTest', 'ResourceServiceTest']
const scheduled = 'linksScheduledFeignCallsAndRestoresTheExecutorThread'

/** 创建最小 Maven 资源树，由模拟命令生成归档与测试报告。 */
function fixture(t, mode) {
  const parent = realpathSync(tmpdir())
  const base = mkdtempSync(join(parent, 'ruoyi-package-test-'))
  t.after(() => {
    assert.equal(dirname(realpathSync(base)), parent)
    assert(basename(base).startsWith('ruoyi-package-test-'))
    rmSync(base, {recursive: true, force: true})
  })
  const root = join(base, 'project')
  const repo = join(base, 'shared maven', 'repository')
  const resources = 'ruoyi-admin/src/main/resources'
  const local = join(root, 'server', resources)
  mkdirSync(local, {recursive: true})
  writeFileSync(join(root, 'server/pom.xml'), '<project/>')
  for (const name of ['application.yml', 'application-prod.yaml', 'application-test.properties', 'banner.txt']) {
    writeFileSync(join(local, name), name)
  }
  const events = []
  let workspace
  function run(command, args, {cwd}) {
    events.push(command)
    if (command === 'git') {
      workspace = dirname(args[2].slice('--output='.length))
      assert.equal(cwd, root)
      assert.deepEqual(args, ['archive', '--format=tar', '--output=' + join(workspace, 'server.tar'), 'HEAD', '--', 'server'])
      create({cwd, file: join(workspace, 'server.tar'), sync: true}, ['server'])
      return
    }
    assert.equal(command, 'flock')
    assert.equal(cwd, join(workspace, 'server'))
    assert.deepEqual(readdirSync(join(cwd, resources)), ['banner.txt'])
    assert.deepEqual(args.slice(0, 8), ['--wait', '1800', join(repo, '.ruoyi.lock'), 'mvn', '-B', '-ntp', '-f', join(cwd, 'pom.xml')])
    assert(args.includes('-Dmaven.repo.local=' + repo))
    assert(args.includes('-Dtest=' + [...suites, '!*IntegrationTest', '!*IT', '!OperLogContextTest#' + scheduled].join(',')))
    assert(args.includes('-DskipITs=true') && args.includes('-Dxxl.job.enabled=false'))
    assert.deepEqual(args.slice(-2), ['clean', 'package'])
    if (mode === 'fail') throw new Error('模拟构建失败')
    const output = join(cwd, 'ruoyi-admin/target')
    mkdirSync(join(output, 'surefire-reports'), {recursive: true})
    for (const suite of suites) {
      let body = '<testcase name="report"/>'
      if (suite === 'OperLogContextTest' && mode === 'empty') body = ''
      if (suite === 'OperLogContextTest' && mode === 'scheduled') body = '<testcase name="' + scheduled + '"/>'
      writeFileSync(join(output, 'surefire-reports', 'TEST-com.ruoyi.' + suite + '.xml'), '<testsuite>' + body + '</testsuite>')
    }
    writeFileSync(join(output, 'ruoyi-admin.jar'), mode === 'noJar' ? '' : 'bytecode')
  }
  return {root, repo, local, events, run, cleaned: () => !existsSync(workspace)}
}

test('临时副本去掉环境文件，单测白名单与共享仓库锁生效，复制 JAR 和报告', t => {
  const f = fixture(t)
  packageBackend(f.repo, f.root, f.run)
  assert.deepEqual(f.events, ['git', 'flock'])
  assert.equal(readFileSync(join(f.local, 'application.yml'), 'utf8'), 'application.yml')
  const target = join(f.root, 'server/ruoyi-admin/target')
  assert.equal(readFileSync(join(target, 'ruoyi-admin.jar'), 'utf8'), 'bytecode')
  assert.equal(readdirSync(join(target, 'surefire-reports')).length, suites.length)
  assert(f.cleaned())
})

test('Maven 仓库拒绝相对路径、顶级目录及工作区内部目录', t => {
  const f = fixture(t)
  for (const bad of ['', './.m2/repository', join(parse(f.root).root, 'top'), f.root, join(f.root, 'nested', 'repo')]) {
    assert.throws(() => packageBackend(bad, f.root, f.run), /MAVEN_REPO/)
  }
  assert.deepEqual(f.events, [])
})

test('命令中断、空报告、定时用例或空 JAR 时不复制产物并清理临时目录', t => {
  for (const [mode, message] of [['fail', /模拟构建失败/], ['empty', /单测报告/], ['scheduled', /定时任务/], ['noJar', /JAR 为空/]]) {
    const f = fixture(t, mode)
    assert.throws(() => packageBackend(f.repo, f.root, f.run), message)
    assert(!existsSync(join(f.root, 'server/ruoyi-admin/target')))
    assert(f.cleaned())
  }
})
