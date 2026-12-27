import type {PageRes, R} from '../types/common'

/** 端内请求控制选项，不写入业务请求体。 */
export interface RequestOptions {
    /** 不附带应用的登录令牌 */
    anonymous?: boolean
    /** 抑制常规失败提示，认证失效仍由请求层处理 */
    silentError?: boolean
    /** 请求超时时间，单位为毫秒 */
    timeout?: number
    /** 允许 PC 端重复发送尚未完成的相同写请求 */
    repeatable?: boolean
}

/** 普通响应或分页响应。请求层按数字业务码判断结果。 */
export type ApiResponse = R<unknown> | PageRes<unknown>

/** 共享 API 依赖的请求接口，两类调用均以 POST 发送 JSON。 */
export interface HttpClient {
    /**
     * 以 POST 查询 JSON 数据，查询与写入共用会话校验。
     *
     * @param url - 相对接口路径
     * @param data - 请求体，无条件时使用空对象
     * @param options - 匿名、超时或错误提示选项
     * @returns 普通或分页业务响应
     */
    query<T extends ApiResponse>(url: string, data?: object, options?: RequestOptions): Promise<T>
    /**
     * 以 POST 提交 JSON 数据，由端内请求层管理在途写入。
     *
     * @param url - 相对接口路径
     * @param data - 写入参数，按接口声明选择字段
     * @param options - 登录态、超时、错误提示或重复提交选项
     * @returns 业务响应，失败时由请求层处理
     */
    post<T extends ApiResponse>(url: string, data?: object, options?: RequestOptions): Promise<T>
}
