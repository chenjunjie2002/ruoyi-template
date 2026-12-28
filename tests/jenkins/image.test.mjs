/** 模拟 Docker CLI，确认镜像只含 JAR 和本环境受管运行文件。 */
import assert from 'node:assert/strict'
import {existsSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync} from 'node:fs'
import {tmpdir} from 'node:os'
import {join} from 'node:path'
import {test} from 'node:test'
import {buildImage, imageName} from '../../scripts/jenkins/image.mjs'

const env = {TARGET: 'test', RELEASE_TAG: 'test-20261228-221200-2', REVISION: '1'.repeat(40)}
const image = 'ruoyi-backend:' + env.RELEASE_TAG
const id = 'sha256:' + '2'.repeat(64)
const runtime = Buffer.from('spring:\n  datasource: private-example\n  data:\n    redis: private-example')
const summary = {javaBaseImage: 'example/java:25'}

function fixture(t, fail) {
  const dir = mkdtempSync(join(tmpdir(), 'ruoyi-image-unit-'))
  t.after(() => rmSync(dir, {recursive: true, force: true}))
  const jar = join(dir, 'jar')
  const output = join(dir, 'backend.tar')
  writeFileSync(jar, 'test-jar')
  writeFileSync(join(dir, '.env'), 'forbidden')
  const actions = []
  let context
  function docker(command, args) {
    assert.equal(command, 'docker')
    assert(!args.join(' ').includes('private-example'))
    const action = args[0] === 'build' ? 'build' : args[1]
    actions.push(action)
    if (action === fail) throw new Error('模拟失败')
    if (action === 'build') {
      context = args.at(-1)
      assert(args.includes('JAVA_BASE_IMAGE=' + summary.javaBaseImage))
      assert(args.includes(image) && args.includes('ruoyi.environment=test'))
      assert(args.includes('org.opencontainers.image.revision=' + env.REVISION))
      assert.deepEqual(readdirSync(context).sort(), ['Dockerfile', 'runtime.yml', 'ruoyi-admin.jar'])
      assert.equal(readFileSync(join(context, 'ruoyi-admin.jar'), 'utf8'), 'test-jar')
      assert.deepEqual(readFileSync(join(context, 'runtime.yml')), runtime)
      const dockerfile = readFileSync(join(context, 'Dockerfile'), 'utf8')
      assert.match(dockerfile, /COPY .*ruoyi-admin.jar runtime.yml \/app\//)
      assert.doesNotMatch(dockerfile, /VOLUME|private-example/)
      return
    }
    assert.equal(args.at(-1), image)
    if (action === 'inspect') return fail === 'id' ? 'invalid' : id + '\n'
    if (action === 'save') writeFileSync(args.at(-2), fail === 'empty' ? '' : 'test-image')
  }
  return {actions, dir, output, cleaned: () => !context || !existsSync(context),
    build: () => buildImage(jar, output, env, {runtime, summary}, docker)}
}

test('构建应用镜像并导出私有归档，清除构建上下文与本地标签', t => {
  const f = fixture(t)
  assert.equal(f.build(), id)
  assert.deepEqual(f.actions, ['build', 'inspect', 'save', 'rm'])
  assert.equal(readFileSync(f.output, 'utf8'), 'test-image')
  assert(f.cleaned())
})

for (const fail of ['build', 'id', 'save', 'empty']) {
  test('构建异常 ' + fail + ' 时清理含有配置的上下文', t => {
    const f = fixture(t, fail)
    assert.throws(f.build, /模拟失败|镜像/)
    assert(f.cleaned())
    assert(!readdirSync(f.dir).some(name => name.startsWith('image-')))
    if (fail !== 'build') assert.equal(f.actions.at(-1), 'rm')
  })
}

test('镜像名称绑定发布环境和版本号', () => {
  assert.equal(imageName('test', env.RELEASE_TAG), image)
  for (const target of ['prod', 'stage']) assert.throws(() => imageName(target, env.RELEASE_TAG))
  assert.throws(() => imageName('test', 'latest'))
})
