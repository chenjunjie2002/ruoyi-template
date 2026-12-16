const fs = require('node:fs')
const path = require('node:path')
const {parseArgs} = require('node:util')
const {sync: run} = require('cross-spawn')

async function upload() {
    const target = process.argv[2]
    const mode = {dev: 'development', test: 'test', prod: 'production'}[target]
    if (!mode) throw new Error('环境参数错误')
    const {values} = parseArgs({
        args: process.argv.slice(3),
        options: {
            version: {type: 'string', short: 'v'},
            desc: {type: 'string', short: 'd'},
            'dry-run': {type: 'boolean'}
        }
    })
    const {loadEnv} = await import('vite')
    const env = loadEnv(mode, __dirname, ['WECHAT_', 'VITE_'])
    const api = new URL(env.VITE_APP_BASE_API)
    if (!values['dry-run'] && (api.hostname.endsWith('.invalid') || api.hostname === 'localhost' || api.protocol !== 'https:')) {
        throw new Error('请在 .env.' + mode + '.local 中设置微信可访问的 HTTPS 接口地址')
    }
    const version = values.version || JSON.parse(fs.readFileSync('src/manifest.json', 'utf8')).versionName
    const desc = values.desc || (mode + ' ' + version)
    const cli = env.WECHAT_CLI_PATH || (process.platform === 'win32'
        ? path.join(process.env['ProgramFiles(x86)'], 'Tencent', '微信web开发者工具', 'cli.bat')
        : '/Applications/wechatwebdevtools.app/Contents/MacOS/cli')
    if (!fs.existsSync(cli)) throw new Error('请在 .env.local 中设置 WECHAT_CLI_PATH')
    const build = run(process.execPath, [process.env.npm_execpath, 'run', 'build:mp-weixin:' + target], {
        stdio: 'inherit',
        env: {...process.env, MINI_ENV: mode}
    })
    if (build.status !== 0) throw build.error || new Error('编译失败')
    const project = path.resolve('dist', 'build', target, 'mp-weixin')
    const config = JSON.parse(fs.readFileSync(path.join(project, 'project.config.json'), 'utf8'))
    console.log({project, appid: config.appid, version, desc, mode})
    if (values['dry-run']) return
    const result = run(cli, ['upload', '--project', project, '--version', version, '--desc', desc], {stdio: 'inherit'})
    if (result.status !== 0) throw result.error || new Error('微信开发者工具上传失败')
}

upload().catch(error => {
    console.error(error.message)
    process.exitCode = 1
})
