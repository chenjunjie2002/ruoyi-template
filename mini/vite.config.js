import {readFileSync} from 'node:fs'
import {fileURLToPath} from 'node:url'
import {defineConfig, loadEnv} from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

export default defineConfig(({mode}) => {
    // HBuilderX 的运行和发行会指定 Vite mode，业务环境由自定义菜单单独选取。
    const target = process.env.UNI_CUSTOM_SCRIPT || process.env.UNI_SCRIPT
    const environment = process.env.MINI_ENV || target?.match(/-(development|test|production)$/)?.[1] || mode
    const {VITE_APP_BASE_API} = loadEnv(environment, __dirname)
    if (!VITE_APP_BASE_API) throw new Error('未配置 VITE_APP_BASE_API')
    console.log('[mini]', process.env.UNI_PLATFORM, environment)
    return {
        envDir: __dirname,
        server: {port: 9090},
        define: {'import.meta.env.VITE_APP_BASE_API': JSON.stringify(VITE_APP_BASE_API)},
        plugins: [
            uni(),
            // 微信端将 App.vue 引用的字体和壁纸内嵌到 WXSS。其余文件使用 uni-app 默认规则。
            process.env.UNI_PLATFORM === 'mp-weixin' && {
                name: 'weixin-ui-assets',
                enforce: 'pre',
                transform(source, id) {
                    if (!id.endsWith('/src/App.vue')) return
                    const assets = {
                        'JetBrainsMono.woff2': 'font/woff2',
                        'ResourceHanRoundedCN-UI.woff2': 'font/woff2',
                        'meadow-light.webp': 'image/webp',
                        'meadow.webp': 'image/webp'
                    }
                    for (const [file, mime] of Object.entries(assets)) {
                        const asset = fileURLToPath(new URL('./src/' + file, import.meta.url))
                        this.addWatchFile(asset)
                        const data = readFileSync(asset, 'base64')
                        source = source.replace('./' + file, 'data:' + mime + ';base64,' + data)
                    }
                    return source
                }
            }
        ]
    }
})
