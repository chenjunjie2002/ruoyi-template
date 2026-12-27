import {guardRequest} from './version'
import config from '@/config'
import {getToken} from '@/utils/auth'
import {SUCCESS_CODE, UNAUTHORIZED_CODE, errorMessage} from '@shared/error-code'
import {toast} from '@/utils/common'

interface Session {
    token: string
    clearSession(): void
}
let session: Session

// 由应用入口绑定，避免用户状态、登录接口、请求封装互相加载。
export function bindSession(user: Session): void {
    session = user
}

export function sessionCurrent(): boolean {
    if (session.token === getToken()) return true
    // #ifdef H5
    // 同源标签页共用存储。换号后重新载入页面，不能让旧草稿使用新账号发请求。
    window.location.reload()
    // #endif
    return false
}

function checkSession(owner: string): void {
    if (sessionCurrent() && owner === session.token) return
    throw Object.assign(new Error('登录状态已改变，请重新操作'), {notified: true})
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

export default function request<T>(options: RequestOptions): Promise<R<T>> {
    return guardRequest<R<T>>((): Promise<R<T>> => send<R<T>>(options))
}

export function requestPage<T>(url: string, data: BasePageDto): Promise<PageRes<T>> {
    return guardRequest<PageRes<T>>((): Promise<PageRes<T>> => send<PageRes<T>>({url, data}))
}

async function send<T extends R<unknown> | PageRes<unknown>>(options: RequestOptions): Promise<T> {
    const owner: string = session.token
    checkSession(owner)
    const token: string = options.anonymous ? '' : owner
    const header: Record<string, string> = {'Content-Type': 'application/json'}
    if (token) header.Authorization = 'Bearer ' + token
    let response: UniApp.RequestSuccessCallbackResult
    try {
        response = await uni.request({
            url: config.baseUrl + options.url,
            method: 'POST',
            timeout: options.timeout ?? 10000,
            data: options.data ?? {},
            header,
            dataType: 'json'
        })
    } catch (error: unknown) {
        checkSession(owner)
        const message: string = (error as {errMsg?: string})?.errMsg || (error instanceof Error ? error.message : '')
        if (!options.silentError) toast(message.includes('timeout') ? '系统接口请求超时' : '后端接口连接异常')
        throw Object.assign(new Error(message), {notified: !options.silentError})
    }
    checkSession(owner)
    const data: T = response.data as T
    const code: number = response.statusCode === 200 ? data?.code : response.statusCode
    if (code === SUCCESS_CODE) return data

    const message: string = errorMessage(code, data && typeof data === 'object' && 'message' in data ? data.message : (data as R<unknown>)?.msg)
    // 失效会话在本地清除，避免再次请求需要登录的接口。
    if (code === UNAUTHORIZED_CODE && token) {
        session.clearSession()
        // #ifdef MP-WEIXIN
        wx.disableAlertBeforeUnload?.()
        // #endif
        uni.reLaunch({url: '/pages/login'})
    }
    const notified: boolean = !options.silentError || code === UNAUTHORIZED_CODE
    if (notified) toast(message)
    throw Object.assign(new Error(message), {code, notified})
}
