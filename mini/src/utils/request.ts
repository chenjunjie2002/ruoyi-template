import {sessionChangedMessage} from '@shared/stores/user'
import {strFromU8} from 'fflate'
import {REQUEST_TIMEOUT, UPLOAD_TIMEOUT} from '@shared/constants/request'
import type {ApiResponse, HttpClient, RequestOptions as CommonOptions} from '@shared/api/client'
import type {R} from '@shared/types/common'
export type {R, BasePageDto, PageRes} from '@shared/types/common'
import {guardRequest} from './version'
import config from '@/config'
import {getToken} from '@/utils/auth'
import {SUCCESS_CODE, UNAUTHORIZED_CODE, errorMessage, networkErrorMessage} from '@shared/error-code'
import {toast} from '@/utils/common'

/** 客户端会话引用，用于校验响应归属和处理认证失效。 */
interface Session {
    /** 当前用户的登录令牌 */
    token: string
    /**
     * 清除失效会话的令牌、用户信息及权限缓存。
     */
    clearSession(): void
}
let session: Session

// 由应用入口绑定，避免用户状态、登录接口、请求封装互相加载。
/**
 * 在应用初始化时绑定当前用户状态，供请求前后核对登录身份。
 *
 * @param user - 用户状态和会话清理方法
 */
export function bindSession(user: Session): void {
    session = user
}

/**
 * 比较内存会话与本地令牌，H5 换号时重新加载页面。
 *
 * @returns 当前会话是否仍有效地对应存储中的令牌
 */
export function sessionCurrent(): boolean {
    if (session.token === getToken()) return true
    // #ifdef H5
    // 同源标签页共用存储。换号后重新载入页面，不能让旧草稿使用新账号发请求。
    window.location.reload()
    // #endif
    return false
}

/**
 * 校验请求发起者，换号后抛出异常阻止旧响应回写。
 *
 * @param owner - 请求发起时的会话令牌
 */
function checkSession(owner: string): void {
    if (sessionCurrent() && owner === session.token) return
    throw Object.assign(new Error(sessionChangedMessage), {notified: true})
}

/** 端内请求控制选项，不写入业务请求体。 */
interface RequestOptions extends CommonOptions {
    /** 相对于应用接口前缀的路径 */
    url: string
    /** 随 POST 提交的 JSON 请求体 */
    data?: object
}

/**
 * 经过版本锁检查后将查询或写入交给移动端请求层。
 *
 * @param url - 相对接口路径
 * @param data - JSON 请求参数
 * @param options - 端内请求选项
 * @returns 普通或分页业务响应体
 */
function request<T extends ApiResponse>(url: string, data?: object, options?: CommonOptions): Promise<T> {
    return guardRequest<T>((): Promise<T> => send<T>({...options, url, data}))
}

/**
 * 为 H5 和微信小程序绑定共享 API 的查询、写入入口。
 *
 * @returns 两类请求均由 uni.request 发送的客户端
 */
export function apiClient(): HttpClient {
    return {query: request, post: request}
}

/**
 * 发送带会话校验的 POST 请求，二进制响应交给下载方法识别。
 *
 * @param options - 请求参数
 * @param binary - 是否按字节读取
 * @returns 通过会话归属检查的响应
 */
async function transport(options: RequestOptions, binary: boolean): Promise<UniApp.RequestSuccessCallbackResult> {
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
            timeout: options.timeout ?? REQUEST_TIMEOUT,
            data: options.data ?? {},
            header,
            dataType: binary ? 'text' : 'json',
            responseType: binary ? 'arraybuffer' : 'text'
        })
    } catch (error: unknown) {
        checkSession(owner)
        const message: string = (error as {errMsg?: string})?.errMsg || (error instanceof Error ? error.message : '')
        if (!options.silentError) toast(networkErrorMessage(message))
        throw Object.assign(new Error(message), {notified: !options.silentError})
    }
    checkSession(owner)
    return response
}

/**
 * 校验普通和下载接口返回的业务响应并处理认证失效。
 *
 * @typeParam T - 业务回执类型
 * @param response - 传输层响应
 * @param options - 匿名与提示选项
 * @returns 成功的普通或分页响应
 */
function checkResponse<T extends ApiResponse>(response: UniApp.RequestSuccessCallbackResult, options: RequestOptions): T {
    const token: string = options.anonymous ? '' : session.token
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

/**
 * 发送 POST 请求并校验业务码。
 *
 * @typeParam T - 普通或分页响应类型
 * @param options - 请求参数
 * @returns 校验成功的响应
 */
async function send<T extends ApiResponse>(options: RequestOptions): Promise<T> {
    return checkResponse<T>(await transport(options, false), options)
}

/**
 * 下载 Excel。只放行带 ZIP 文件头的工作簿，JSON 错误按普通接口处理。
 *
 * @param url - 业务导出或模板路径
 * @param data - 不含分页参数的筛选条件
 * @returns XLSX 文件字节
 */
export function requestSheet(url: string, data: object): Promise<ArrayBuffer> {
    return guardRequest<ArrayBuffer>(async (): Promise<ArrayBuffer> => {
        const options: RequestOptions = {url, data, timeout: UPLOAD_TIMEOUT}
        const response: UniApp.RequestSuccessCallbackResult = await transport(options, true)
        if (response.data instanceof ArrayBuffer) {
            const bytes: Uint8Array = new Uint8Array(response.data)
            if (response.statusCode === SUCCESS_CODE && bytes[0] === 0x50 && bytes[1] === 0x4b && bytes[2] === 3 && bytes[3] === 4) {
                return response.data
            }
            try {
                response.data = JSON.parse(strFromU8(bytes))
            } catch {
                response.data = {}
            }
        }
        checkResponse(response, options)
        throw new Error('未收到有效的 Excel 文件')
    })
}
