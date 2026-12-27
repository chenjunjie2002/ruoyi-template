import assert from 'node:assert/strict'
import type {PageRes, R} from '../types/common'

/** 跨端浏览器测试读取的 JSON 对象。 */
export type JsonRow = Record<string, unknown>
/**
 * 普通或分页请求共同检查的响应字段。
 *
 * @typeParam T - 接口 data 字段的实际类型
 */
export type JsonResult<T = unknown> = Pick<R<T>, 'code' | 'data'> & Partial<Pick<R<T>, 'msg'> & Omit<PageRes<unknown>, 'code' | 'data'>>

/**
 * 接口契约约定的成功码，测试独立验证数字 200。
 *
 * @see [SUCCESS_CODE](../error-code.ts)
 */
export const expectedSuccessCode: 200 = 200

/**
 * 检查业务请求的传输格式，不在错误中输出密码、令牌或完整请求体。
 *
 * @param path - 不含查询参数的接口路径
 * @param method - 实际 HTTP 方法
 * @param contentType - 请求的媒体类型
 * @param body - 解析后的请求体
 * @throws 方法、媒体类型或顶层字段不符合 JSON 接口约定时抛出断言错误
 */
export function assertJsonRequest(path: string, method: string, contentType: string | undefined, body: unknown): asserts body is JsonRow {
    assert.equal(method, 'POST', path + ' 需要 POST')
    assert.match(contentType ?? '', /^application\/json(?:\s*;|$)/i, path + ' 需要 JSON 请求')
    assert(body !== null && typeof body === 'object' && !Array.isArray(body) && !('params' in body), path + ' 非标准请求体')
}

/**
 * 检查成功和预期拒绝场景，防止缺失或字符串业务码被误判为拒绝。
 *
 * @param path - 接口路径
 * @param code - 响应中的业务码
 * @param success - 是否预期成功
 * @throws 业务码无效或执行结果与预期不一致时抛出断言错误
 */
export function assertBusinessCode(path: string, code: unknown, success: boolean = true): void {
    assert(typeof code === 'number' && Number.isInteger(code) && code > 0, path + ' 业务码必须为正整数')
    assert((code === expectedSuccessCode) === success, path + ' 业务码 ' + code + (success ? '，预期成功' : '，预期拒绝'))
}

/**
 * 检查成功的分页响应，空列表同样需要完整的页码、总数和提示。
 *
 * @param path - 分页接口路径
 * @param request - 已校验的顶层请求字段
 * @param result - 实际响应
 * @throws 分页结构、数量或当前页与请求不符时抛出断言错误
 */
export function assertPagination(path: string, request: JsonRow, result: JsonResult): void {
    const {pageNum, pageSize, total, pages, data}: JsonResult = result
    assertBusinessCode(path, result.code)
    assert(typeof result.message === 'string' && !('rows' in result), path + ' 分页响应应使用顶层 message 和 data')
    assert(typeof pageNum === 'number' && Number.isInteger(pageNum) && pageNum > 0 && pageNum === request.pageNum, path + ' 页码不匹配')
    assert(typeof pageSize === 'number' && Number.isInteger(pageSize) && pageSize > 0 && pageSize === request.pageSize, path + ' 每页数量不匹配')
    assert(typeof total === 'number' && Number.isInteger(total) && total >= 0, path + ' 记录总数无效')
    assert.equal(pages, Math.ceil(total / pageSize), path + ' 总页数错误')
    assert(Array.isArray(data) && data.length <= Math.min(total, pageSize), path + ' 分页数据无效')
}

/**
 * 保证登录请求在途时无法切换账号或修改密码。
 *
 * @param locked - 两个输入框是否均已禁止编辑
 * @throws 登录表单未锁定时抛出断言错误
 */
export function assertLoginLocked(locked: boolean): void {
    assert(locked, '等待登录时不能切换账号和密码')
}
