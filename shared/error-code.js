// 三端普通业务请求只认数字 200 成功。业务细分编号随异常透传，提示取服务端 msg。
export const SUCCESS_CODE = 200
export const UNAUTHORIZED_CODE = 401
export const FORBIDDEN_CODE = 403
export const WARNING_CODE = 601
export const forbiddenMessage = '当前操作没有权限'

export function errorMessage(code, message) {
  if (code === UNAUTHORIZED_CODE) return '认证失败，无法访问系统资源'
  if (code === FORBIDDEN_CODE) return forbiddenMessage
  if (code === 404) return '访问资源不存在'
  return typeof message === 'string' && message.trim() ? message : '系统未知错误，请反馈给管理员'
}
