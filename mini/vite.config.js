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
        plugins: [uni()]
    }
})
