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
