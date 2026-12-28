/** Jenkins 本机构建应用镜像。独立上下文仅含 Dockerfile、JAR 和本环境的受管 YAML。 */
import {execFileSync} from 'node:child_process'
import {chmodSync, copyFileSync, mkdtempSync, rmSync, statSync, writeFileSync} from 'node:fs'
import {dirname, join} from 'node:path'

export function imageName(target, tag) {
  if (!['test', 'prod'].includes(target) || !new RegExp('^' + target + '-[0-9]{8}-[0-9]{6}-[1-9][0-9]*$').test(tag)) {
    throw new Error('镜像版本与部署环境不一致')
  }
  return 'ruoyi-backend:' + tag
}

export function buildImage(jar, output, env, {summary, runtime}, run = execFileSync) {
  const image = imageName(env.TARGET, env.RELEASE_TAG)
  if (!/^[0-9a-f]{40}$/.test(env.REVISION) || !runtime?.length) throw new Error('缺少提交或后端运行配置')
  const context = mkdtempSync(join(dirname(output), 'image-'))
  let built = false
  try {
    copyFileSync(join(import.meta.dirname, 'Dockerfile'), join(context, 'Dockerfile'))
    copyFileSync(jar, join(context, 'ruoyi-admin.jar'))
    writeFileSync(join(context, 'runtime.yml'), runtime, {mode: 0o600, flag: 'wx'})
    run('docker', ['build', '--build-arg', 'JAVA_BASE_IMAGE=' + summary.javaBaseImage, '--tag', image,
      '--label', 'org.opencontainers.image.revision=' + env.REVISION, '--label', 'ruoyi.environment=' + env.TARGET,
      context], {stdio: 'inherit'})
    built = true
    const id = run('docker', ['image', 'inspect', '--format', '{{.Id}}', image], {encoding: 'utf8'}).trim()
    if (!/^sha256:[0-9a-f]{64}$/.test(id)) throw new Error('应用镜像 ID 无效')
    run('docker', ['image', 'save', '--output', output, image], {stdio: 'inherit'})
    chmodSync(output, 0o600)
    if (!statSync(output).size) throw new Error('应用镜像包为空')
    return id
  } finally {
    rmSync(context, {recursive: true, force: true})
    if (built) {
      try {
        run('docker', ['image', 'rm', '--no-prune', image], {stdio: 'ignore'})
      } catch {
        console.warn('请检查构建节点残留的应用镜像', image)
      }
    }
  }
}
