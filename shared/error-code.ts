// 三端普通业务请求只认数字 200 成功。业务细分编号随异常透传，提示取服务端 msg。
export const SUCCESS_CODE: 200 = 200
export const UNAUTHORIZED_CODE: 401 = 401
export const FORBIDDEN_CODE: 403 = 403
export const WARNING_CODE: 601 = 601
export const VERSION_CONFLICT_CODE: 100002 = 100002
export const REGION_VERSION_CONFLICT_CODE: 120009 = 120009
export const forbiddenMessage: '当前操作没有权限' = '当前操作没有权限'

export function isVersionConflict(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'code' in error &&
    (error.code === VERSION_CONFLICT_CODE || error.code === REGION_VERSION_CONFLICT_CODE)
}

export function errorMessage(code: unknown, message?: unknown): string {
  if (code === UNAUTHORIZED_CODE) return '认证失败，无法访问系统资源'
  if (code === FORBIDDEN_CODE) return forbiddenMessage
  if (code === 404) return '访问资源不存在'
  return typeof message === 'string' && message.trim() ? message : '系统未知错误，请反馈给管理员'
}
