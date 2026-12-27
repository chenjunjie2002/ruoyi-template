/** 应用可见时的版本轮询间隔，单位为毫秒。 */
export const VERSION_INTERVAL: number = 60_000
/** 单次版本探测的超时时间，单位为毫秒。 */
export const VERSION_TIMEOUT: number = 10_000
/** 移动端更新提示失败后的重试间隔，单位为毫秒。 */
export const VERSION_RETRY_DELAY: number = 1_000
/** 匿名查询服务端版本的 POST 路径，请求体为空对象。 */
export const SERVER_VERSION_PATH: string = '/system/version'
/** PC 与 H5 检测前端资源版本时读取的静态清单文件名。 */
export const RESOURCE_VERSION_FILE: string = 'version.json'
/** 检测到后端版本变化时的强制更新提示。 */
export const FORCE_UPDATE: string = '强制更新'
/** 前端静态资源或小程序包更新时的提示。 */
export const RESOURCE_UPDATE: string = '更新资源'
/** 更新确认按钮的显示文字。 */
export const RELOAD_LABEL: string = '重新加载'
