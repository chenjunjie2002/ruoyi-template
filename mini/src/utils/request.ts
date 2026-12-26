import {guardRequest} from './version'
import config from '@/config'
import {getToken} from '@/utils/auth'
import {errorMessage, SUCCESS_CODE, UNAUTHORIZED_CODE} from '@shared/error-code'
import {toast} from '@/utils/common'

let clearSession: () => void

// 由应用入口绑定，避免用户状态、登录接口、请求封装互相加载。
export function bindSessionCleanup(cleanup: () => void) {
    clearSession = cleanup
}

interface RequestOptions {
    url: string
    data?: object
    anonymous?: boolean
    silentError?: boolean
    timeout?: number
}

export interface R<T> {
    code: number
    data: T
    msg: string
}

export interface BasePageDto {
    pageNum: number
    pageSize: number
}

export interface PageRes<T> extends BasePageDto {
    code: number
    message: string
    total: number
    pages: number
    data: T[]
}

export default function request<T = void>(options: RequestOptions) {
    return guardRequest(() => send<R<T>>(options))
}

export function requestPage<T>(url: string, data: BasePageDto) {
    return guardRequest(() => send<PageRes<T>>({url, data}))
}

async function send<T extends R<unknown> | PageRes<unknown>>(options: RequestOptions): Promise<T> {
    const token = options.anonymous ? '' : getToken()
    const header: Record<string, string> = {'Content-Type': 'application/json'}
    if (token) header.Authorization = 'Bearer ' + token
    let response
    try {
        response = await uni.request({
            url: config.baseUrl + options.url,
            method: 'POST',
            timeout: options.timeout ?? 10000,
            data: options.data ?? {},
            header,
            dataType: 'json'
        })
    } catch (error) {
        const message = (error as { errMsg?: string })?.errMsg || (error instanceof Error ? error.message : '')
        if (!options.silentError) toast(message.includes('timeout') ? '系统接口请求超时' : '后端接口连接异常')
        throw Object.assign(new Error(message), {notified: !options.silentError})
    }
    const data = response.data as T
    const code = response.statusCode === 200 ? data?.code : response.statusCode
    if (code === SUCCESS_CODE) return data

    const message = errorMessage(code, data && typeof data === 'object' && 'message' in data ? data.message : (data as R<unknown>)?.msg)
    // 失效会话在本地清除，避免再次请求需要登录的接口。
    if (code === UNAUTHORIZED_CODE && token && token === getToken()) {
        clearSession()
        // #ifdef MP-WEIXIN
        wx.disableAlertBeforeUnload?.()
        // #endif
        uni.reLaunch({url: '/pages/login'})
    }
    const notified = !options.silentError || code === UNAUTHORIZED_CODE
    if (notified) toast(message)
    throw Object.assign(new Error(message), {code, notified})
}
