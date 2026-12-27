// 三端普通业务请求只认数字 200 成功。业务细分编号随异常透传，提示取服务端 msg。
/** 普通 JSON 和分页接口的成功业务码，按数字 200 严格判断。 */
export const SUCCESS_CODE: 200 = 200
/** 登录状态失效或未通过认证的业务码。 */
export const UNAUTHORIZED_CODE: 401 = 401
/** 当前账号缺少操作权限的业务码。 */
export const FORBIDDEN_CODE: 403 = 403
/** PC 端以警告形式展示的业务码。 */
export const WARNING_CODE: 601 = 601
/** 记录已被删除或修改，需要重新读取的通用业务码。 */
export const VERSION_CONFLICT_CODE: 100002 = 100002
/** 地区记录不存在或版本已变化时返回的业务码。 */
export const REGION_VERSION_CONFLICT_CODE: 120009 = 120009
/** 无权访问业务资源时展示的统一提示。 */
export const forbiddenMessage: '当前操作没有权限' = '当前操作没有权限'

/** 请求无法连接到服务端时的默认提示。 */
export const connectionError: string = '后端接口连接异常'
/** 文件传输失败时的兜底提示。 */
export const uploadError: string = '上传失败'
/** 图片上传未成功且请求层尚未提示时的文案。 */
export const imageUploadError: string = '上传图片失败'
/** 图片预览或裁剪无法读取所选文件时的提示。 */
export const imageReadError: string = '图片无法读取，请重新选择'
/** 剪贴板写入未成功时的提示。 */
export const copyError: string = '复制失败'
/** 编辑记录缺少乐观锁版本时的提示。 */
export const missingVersionError: string = '记录缺少版本号'

/**
 * 根据请求失败原因选择连接或超时提示，保留调用方已知的其他错误。
 *
 * @param reason - 请求适配器返回的错误信息
 * @param fallback - 无法识别时使用的提示，移动端默认隐藏底层网络细节
 * @returns 面向用户的请求失败提示
 */
export function networkErrorMessage(reason: string, fallback: string = connectionError): string {
  if (reason.includes('timeout')) return '系统接口请求超时'
  return reason === 'Network Error' ? connectionError : fallback
}

/**
 * 判断请求层是否已处理错误提示，避免页面重复弹出。
 *
 * @param error - 请求拒绝或页面捕获的异常
 * @returns 错误已标记为提示过时返回 true
 */
export function isNotified(error: unknown): error is {notified: true} {
  return typeof error === 'object' && error !== null && 'notified' in error && error.notified === true
}

/**
 * 识别普通业务及地区管理的版本冲突。
 *
 * @param error - 请求层抛出的错误
 * @returns 是否需要重新读取记录
 */
export function isVersionConflict(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error &&
    (error.code === VERSION_CONFLICT_CODE || error.code === REGION_VERSION_CONFLICT_CODE)
}

/**
 * 为业务错误选择客户端提示。
 *
 * @param code - 业务码或 HTTP 状态码
 * @param message - 普通响应的 msg 或分页响应的 message
 * @returns 认证、权限或资源缺失的固定文案，其他错误优先使用服务端消息
 */
export function errorMessage(code: unknown, message?: unknown): string {
  if (code === UNAUTHORIZED_CODE) return '认证失败，无法访问系统资源'
  if (code === FORBIDDEN_CODE) return forbiddenMessage
  if (code === 404) return '访问资源不存在'
  return typeof message === 'string' && message.trim() ? message : '系统未知错误，请反馈给管理员'
}
