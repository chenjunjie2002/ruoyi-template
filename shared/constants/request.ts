/** 普通业务请求的默认超时时间，单位为毫秒。 */
export const REQUEST_TIMEOUT: number = 10_000
/** 获取验证码的超时时间，单位为毫秒。 */
export const CAPTCHA_TIMEOUT: number = 20_000
/** 读取或同步年度日历的超时时间，单位为毫秒。 */
export const HOLIDAY_TIMEOUT: number = 18_000
/** 文件传输及 PC Excel 导入的超时时间，单位为毫秒。 */
export const UPLOAD_TIMEOUT: number = 120_000
/** 单文件上限，按原始字节数计算，最大 10 MiB。 */
export const MAX_UPLOAD_BYTES: number = 10 * 1024 * 1024
