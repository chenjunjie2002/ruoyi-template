import {readFileSync} from 'node:fs'
import type {IncomingMessage, ServerResponse} from 'node:http'
import {fileURLToPath} from 'node:url'
import type {Plugin, ViteDevServer} from 'vite'
import {RESOURCE_VERSION_FILE} from './constants/version'

/** 随字体和图标一起分发的授权文件。PC 使用文件名，移动端沿用原有静态路径。 */
const licensePaths: Readonly<Record<string, string>> = {
    /** Fluent 彩色图标。 */
    'Fluent-System-Icons-LICENSE.txt': 'static/Fluent-System-Icons-LICENSE.txt',
    /** 数字和代码字体。 */
    'JetBrainsMono-OFL.txt': 'static/font/JetBrainsMono-OFL.txt',
    /** 思源黑体。 */
    'NotoSansSC-OFL.txt': 'static/font/NotoSansSC-OFL.txt',
    /** 资源圆体。 */
    'ResourceHanRounded-OFL.txt': 'static/font/ResourceHanRounded-OFL.txt'
}

/** 由各端 Vite 配置决定资源路径和版本清单的发布范围。 */
interface AssetOptions {
    /** H5 和微信小程序沿用 static 目录，PC 使用站点根目录。 */
    mobile: boolean
    /** 当前端独立生成的构建版本。微信不传，由平台管理包更新。 */
    version?: string
}

/**
 * 在开发和构建时按原路径提供授权文件，构建时按需输出浏览器版本清单。
 * 业务图片和字体由各端入口显式导入，避免静态目录再次复制。
 *
 * @param options - 当前端的资源路径和版本设置
 * @returns 仅供构建配置使用的 Vite 插件
 */
export function sharedAssets(options: AssetOptions): Plugin {
    const files: Map<string, string> = new Map<string, string>()
    for (const [name, mobilePath] of Object.entries(licensePaths)) {
        const fileName: string = options.mobile ? mobilePath : name
        files.set(fileName, fileURLToPath(new URL('./assets/licenses/' + name, import.meta.url)))
    }
    return {
        name: 'shared-assets',
        /**
         * 开发服务器只响应清单中的授权文本，不向源码目录写入副本。
         *
         * @param server - 当前端的 Vite 开发服务器
         */
        configureServer(server: ViteDevServer): void {
            server.middlewares.use((req: IncomingMessage, res: ServerResponse, next: () => void): void => {
                const file: string | undefined = files.get(req.url?.split('?')[0].slice(1) ?? '')
                if (!file || (req.method !== 'GET' && req.method !== 'HEAD')) return next()
                res.setHeader('Content-Type', 'text/plain; charset=utf-8')
                res.end(readFileSync(file))
            })
        },
        /** 逐份原样发布授权文本，PC 与 H5 同步发布当前构建的版本。 */
        generateBundle(): void {
            for (const [fileName, file] of files) {
                this.addWatchFile(file)
                this.emitFile({type: 'asset', fileName, source: readFileSync(file)})
            }
            if (options.version !== undefined) {
                this.emitFile({type: 'asset', fileName: RESOURCE_VERSION_FILE, source: JSON.stringify({version: options.version})})
            }
        }
    }
}
