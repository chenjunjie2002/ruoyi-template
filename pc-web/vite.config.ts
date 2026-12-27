import type {ConfigEnv, UserConfig} from 'vite'
import {randomUUID} from 'node:crypto'
import {defineConfig, loadEnv} from 'vite'
import path from 'path'
import createVitePlugins from './vite/plugins'


// https://vitejs.dev/config/
export default defineConfig(({mode, command}: ConfigEnv): UserConfig => {
    const version: string = command === 'build' && mode !== 'development' ? randomUUID() : ''
    const env: Record<string, string> = loadEnv(mode, process.cwd())
    const baseUrl: string = env.VITE_APP_BASE_URL // 后端接口
    console.log(baseUrl)
    const {VITE_APP_ENV}: typeof env = env
    return {
        // 部署生产环境和开发环境下的URL。
        // 默认情况下，vite 会假设你的应用是被部署在一个域名的根路径上
        // 例如 https://www.ruoyi.vip/。如果应用被部署在一个子路径上，你就需要用这个选项指定这个子路径。例如，如果你的应用被部署在 https://www.ruoyi.vip/admin/，则设置 baseUrl 为 /admin/。
        base: VITE_APP_ENV === 'production' ? '/' : '/',
        // 文件预览和打包下载按需加载，避免首次使用时重新预构建导致页面刷新。
        optimizeDeps: {include: ['@e965/xlsx', 'fflate']},
        define: {'import.meta.env.VITE_RESOURCE_VERSION': JSON.stringify(version)},
        plugins: [
            ...createVitePlugins(env, command === 'build'),
            {
                name: 'resource-version',
                apply: 'build',
                generateBundle(): void {
                    this.emitFile({type: 'asset', fileName: 'version.json', source: JSON.stringify({version})})
                }
            }
        ],
        resolve: {
            dedupe: ['@fluentui/svg-icons'],
            // https://cn.vitejs.dev/config/#resolve-alias
            alias: {
                // 设置路径
                '@shared': path.resolve(__dirname, '../shared'),
                '~': path.resolve(__dirname, './'),
                // 设置别名
                '@': path.resolve(__dirname, './src')
            },
            // https://cn.vitejs.dev/config/#resolve-extensions
            extensions: ['.mjs', '.js', '.ts', '.jsx', '.tsx', '.json', '.vue']
        },
        // 打包配置
        build: {
            // https://vite.dev/config/build-options.html
            sourcemap: command === 'build' ? false : 'inline',
            outDir: 'dist',
            assetsDir: 'assets',
            chunkSizeWarningLimit: 2000,
            rollupOptions: {
                output: {
                    chunkFileNames: 'static/js/[name]-[hash].js',
                    entryFileNames: 'static/js/[name]-[hash].js',
                    assetFileNames: 'static/[ext]/[name]-[hash].[ext]'
                }
            }
        },
        // vite 相关配置
        server: {
            port: 80,
            host: true,
            open: true,
            proxy: {
                // https://cn.vitejs.dev/config/#server-proxy
                '/dev-api': {
                    target: baseUrl,
                    changeOrigin: true,
                    rewrite: (p: string): string => p.replace(/^\/dev-api/, '')
                },
                // springdoc proxy
                '^/v3/api-docs/(.*)': {
                    target: baseUrl,
                    changeOrigin: true,
                }
            }
        },
        css: {
            postcss: {
                plugins: [
                    {
                        postcssPlugin: 'internal:charset-removal',
                        AtRule: {
                            charset: (atRule: import('postcss').AtRule): void => {
                                if (atRule.name === 'charset') {
                                    atRule.remove()
                                }
                            }
                        }
                    }
                ]
            }
        }
    }
})

