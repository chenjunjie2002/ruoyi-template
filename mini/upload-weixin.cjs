/** @type {typeof import('node:fs')} */
const fs = require('node:fs')
/** @type {typeof import('node:path')} */
const path = require('node:path')
/** @type {typeof import('node:util')} */
const {parseArgs} = require('node:util')
/** @type {{sync: typeof import('node:child_process').spawnSync}} */
const {sync: run} = require('cross-spawn')

/** @returns {Promise<void>} */
async function upload() {
    /** @type {string} */
    const target = process.argv[2]
    /** @type {Record<string, string>} */
    const modes = {dev: 'development', test: 'test', prod: 'production'}
    /** @type {string | undefined} */
    const mode = modes[target]
    if (!mode) throw new Error('环境参数错误')
    /** @type {{values: {version?: string, desc?: string, 'dry-run'?: boolean}}} */
    const {values} = parseArgs({
        args: process.argv.slice(3),
        options: {
            version: {type: 'string', short: 'v'},
            desc: {type: 'string', short: 'd'},
            'dry-run': {type: 'boolean'}
        }
    })
    /** @type {typeof import('vite')} */
    const {loadEnv} = await import('vite')
    /** @type {Record<string, string>} */
    const env = loadEnv(mode, __dirname, ['WECHAT_', 'VITE_'])
    /** @type {URL} */
    const api = new URL(env.VITE_APP_BASE_API)
    if (!values['dry-run'] && (api.hostname.endsWith('.invalid') || api.hostname === 'localhost' || api.protocol !== 'https:')) {
        throw new Error('请在 .env.' + mode + '.local 中设置微信可访问的 HTTPS 接口地址')
    }
    /** @type {string} */
    const version = values.version || JSON.parse(fs.readFileSync('src/manifest.json', 'utf8')).versionName
    /** @type {string} */
    const desc = values.desc || (mode + ' ' + version)
    /** @type {string} */
    const cli = env.WECHAT_CLI_PATH || (process.platform === 'win32'
        ? path.join(/** @type {string} */ (process.env['ProgramFiles(x86)']), 'Tencent', '微信web开发者工具', 'cli.bat')
        : '/Applications/wechatwebdevtools.app/Contents/MacOS/cli')
    if (!fs.existsSync(cli)) throw new Error('请在 .env.local 中设置 WECHAT_CLI_PATH')
    /** @type {import('node:child_process').SpawnSyncReturns<Buffer>} */
    const build = run(process.execPath, [/** @type {string} */ (process.env.npm_execpath), 'run', 'build:mp-weixin:' + target], {
        stdio: 'inherit',
        env: {...process.env, MINI_ENV: mode}
    })
    if (build.status !== 0) throw build.error || new Error('编译失败')
    /** @type {string} */
    const project = path.resolve('dist', 'build', target, 'mp-weixin')
    /** @type {{appid: string}} */
    const config = JSON.parse(fs.readFileSync(path.join(project, 'project.config.json'), 'utf8'))
    console.log({project, appid: config.appid, version, desc, mode})
    if (values['dry-run']) return
    /** @type {import('node:child_process').SpawnSyncReturns<Buffer>} */
    const result = run(cli, ['upload', '--project', project, '--version', version, '--desc', desc], {stdio: 'inherit'})
    if (result.status !== 0) throw result.error || new Error('微信开发者工具上传失败')
}

upload().catch(/** @param {Error} error @returns {void} */ (error) => {
    console.error(error.message)
    process.exitCode = 1
})
