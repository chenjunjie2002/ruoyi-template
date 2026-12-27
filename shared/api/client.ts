import type {PageRes, R} from '../types/common'

export interface RequestOptions {
    anonymous?: boolean
    silentError?: boolean
    timeout?: number
    repeatable?: boolean
}

export type ApiResponse = R<unknown> | PageRes<unknown>

// 查询和写入都走 POST。由各端的请求层处理会话、版本更新及重复写入。
export interface HttpClient {
    query<T extends ApiResponse>(url: string, data?: object, options?: RequestOptions): Promise<T>
    post<T extends ApiResponse>(url: string, data?: object, options?: RequestOptions): Promise<T>
}
