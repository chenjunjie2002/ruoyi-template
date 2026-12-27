import {randomUUID} from 'node:crypto'
import {readFileSync} from 'node:fs'
import {basename} from 'node:path'
import {fileURLToPath} from 'node:url'
import {defineConfig, loadEnv, type ConfigEnv, type UserConfig} from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

export default defineConfig(({mode, command}: ConfigEnv): UserConfig => {
    // HBuilderX 的运行和发行会指定 Vite mode，业务环境由自定义菜单单独选取。
    const target: string | undefined = process.env.UNI_CUSTOM_SCRIPT || process.env.UNI_SCRIPT
    const environment: string = process.env.MINI_ENV || target?.match(/-(development|test|production)$/)?.[1] || mode
    const {VITE_APP_BASE_API}: Record<string, string> = loadEnv(environment, __dirname)
    if (!VITE_APP_BASE_API) throw new Error('未配置 VITE_APP_BASE_API')
    const version: string = command === 'build' && environment !== 'development' ? randomUUID() : ''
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
                generateBundle(): void {
                    this.emitFile({type: 'asset', fileName: 'version.json', source: JSON.stringify({version})})
                }
            },
            // 微信端不使用带 ?inline 的 SVG 地址，按实际引用生成本地三倍图。
            process.env.UNI_PLATFORM === 'mp-weixin' && {
                name: 'weixin-ui-assets',
                enforce: 'pre',
                async load(id: string): Promise<string | undefined> {
                    const file: string = id.split('?')[0]
                    if (!file.includes('/@fluentui/svg-icons/icons/') || !file.endsWith('_color.svg')) return
                    const {Resvg}: typeof import('@resvg/resvg-js') = await import('@resvg/resvg-js')
                    const fileName: string = 'assets/icons/' + basename(file, '.svg') + '.png'
                    this.addWatchFile(file)
                    const source: Buffer = new Resvg(readFileSync(file), {fitTo: {mode: 'width', value: 72}}).render().asPng()
                    this.emitFile({type: 'asset', fileName, source})
                    return 'export default ' + JSON.stringify('/' + fileName)
                },
                transform(source: string, id: string): string | undefined {
                    if (!id.endsWith('/src/App.vue')) return
                    const font: string = fileURLToPath(new URL('./src/JetBrainsMono.woff2', import.meta.url))
                    this.addWatchFile(font)
                    return source.replace('./JetBrainsMono.woff2', 'data:font/woff2;base64,' + readFileSync(font, 'base64'))
                }
            }
        ]
    }
})
