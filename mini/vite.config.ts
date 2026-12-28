import {randomUUID} from 'node:crypto'
import {readFileSync} from 'node:fs'
import {basename, dirname, resolve} from 'node:path'
import {fileURLToPath} from 'node:url'
import {defineConfig, loadEnv, type ConfigEnv, type UserConfig} from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import {sharedAssets} from '../shared/vite-assets'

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
            dedupe: ['@fluentui/svg-icons', '@e965/xlsx', 'fflate'],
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
            sharedAssets({mobile: true, version: process.env.UNI_PLATFORM === 'h5' ? version : undefined}),
            // 微信端不使用带 ?inline 的 SVG 地址，按实际引用生成本地三倍图。
            process.env.UNI_PLATFORM === 'mp-weixin' && {
                name: 'weixin-ui-assets',
                enforce: 'pre',
                /**
                 * 将实际引用的彩色图标转换为微信包内的 PNG。
                 *
                 * @param id - Vite 解析后的资源模块标识
                 * @returns 导出本地图片地址的模块源码，其他资源交给后续插件
                 */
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
                /**
                 * 仅在微信样式中内联等宽字体，避免 WXSS 引用外部字体文件。
                 *
                 * @param source - 共享字体样式源码
                 * @param id - Vite 解析后的样式模块标识
                 * @returns 含数据地址的字体样式，其他模块不处理
                 */
                transform(source: string, id: string): string | undefined {
                    if (!id.endsWith('/shared/assets/fonts/jetbrains-mono.css')) return
                    const font: string = resolve(dirname(id), 'JetBrainsMono.woff2')
                    this.addWatchFile(font)
                    return source.replace('./JetBrainsMono.woff2', 'data:font/woff2;base64,' + readFileSync(font, 'base64'))
                }
            }
        ]
    }
})
