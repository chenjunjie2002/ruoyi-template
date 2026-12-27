import {randomUUID} from 'node:crypto'
import {readFileSync} from 'node:fs'
import {basename} from 'node:path'
import {fileURLToPath} from 'node:url'
import {defineConfig, loadEnv} from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

export default defineConfig(({mode, command}) => {
    // HBuilderX 的运行和发行会指定 Vite mode，业务环境由自定义菜单单独选取。
    const target = process.env.UNI_CUSTOM_SCRIPT || process.env.UNI_SCRIPT
    const environment = process.env.MINI_ENV || target?.match(/-(development|test|production)$/)?.[1] || mode
    const {VITE_APP_BASE_API} = loadEnv(environment, __dirname)
    if (!VITE_APP_BASE_API) throw new Error('未配置 VITE_APP_BASE_API')
    const version = command === 'build' && environment !== 'development' ? randomUUID() : ''
    console.log('[mini]', process.env.UNI_PLATFORM, environment)
    return {
        envDir: __dirname,
        resolve: {
            dedupe: ['@fluentui/svg-icons'],
            alias: {'@shared': fileURLToPath(new URL('../shared', import.meta.url))}
        },
        server: {port: 9090},
        define: {
            'import.meta.env.VITE_APP_ENV': JSON.stringify(environment),
            'import.meta.env.VITE_APP_BASE_API': JSON.stringify(VITE_APP_BASE_API),
            'import.meta.env.VITE_RESOURCE_VERSION': JSON.stringify(version)
        },
        plugins: [
            uni(),
            process.env.UNI_PLATFORM === 'h5' && {
                name: 'resource-version',
                apply: 'build',
                generateBundle() {
                    this.emitFile({type: 'asset', fileName: 'version.json', source: JSON.stringify({version})})
                }
            },
            // 微信端不使用带 ?inline 的 SVG 地址，按实际引用生成本地三倍图。
            process.env.UNI_PLATFORM === 'mp-weixin' && {
                name: 'weixin-ui-assets',
                enforce: 'pre',
                async load(id) {
                    const file = id.split('?')[0]
                    if (!file.includes('/@fluentui/svg-icons/icons/') || !file.endsWith('_color.svg')) return
                    const {Resvg} = await import('@resvg/resvg-js')
                    const fileName = 'assets/icons/' + basename(file, '.svg') + '.png'
                    this.addWatchFile(file)
                    const source = new Resvg(readFileSync(file), {fitTo: {mode: 'width', value: 72}}).render().asPng()
                    this.emitFile({type: 'asset', fileName, source})
                    return 'export default ' + JSON.stringify('/' + fileName)
                },
                transform(source, id) {
                    if (!id.endsWith('/src/App.vue')) return
                    const font = fileURLToPath(new URL('./src/JetBrainsMono.woff2', import.meta.url))
                    this.addWatchFile(font)
                    return source.replace('./JetBrainsMono.woff2', 'data:font/woff2;base64,' + readFileSync(font, 'base64'))
                }
            }
        ]
    }
})
