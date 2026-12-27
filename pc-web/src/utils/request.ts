import {REQUEST_TIMEOUT} from '@shared/constants/request'
import type {ApiResponse, HttpClient, RequestOptions as CommonOptions} from '@shared/api/client'
import type {AxiosResponse, InternalAxiosRequestConfig, AxiosInstance} from 'axios'
import {reportError} from '@/plugins/modal'
import {guardRequest} from '@/utils/version'
import axios from 'axios'
import {ElLoading, ElMessage, ElMessageBox} from 'element-plus'
import {getToken} from '@/utils/auth'
import {errorMessage, SUCCESS_CODE, UNAUTHORIZED_CODE, WARNING_CODE} from '@shared/error-code'
import type {BasePageDto, PageRes, R} from '@/types/api/common'
import {blobValidate} from '@/utils/ruoyi'
import {saveAs} from 'file-saver'
import useUserStore from '@/store/modules/user'

/** 是否已提示重新登录，避免并发失效请求重复弹窗。 */
export let isRelogin: { show: boolean } = {show: false}

/** 带业务响应拦截和会话检查的 PC JSON 请求客户端。 */
const service: AxiosInstance = axios.create({
    // axios中请求配置有baseURL选项，表示请求URL公共部分
    baseURL: import.meta.env.VITE_APP_BASE_API,
    // 超时
    timeout: REQUEST_TIMEOUT,
    headers: {'Content-Type': 'application/json;charset=utf-8'}
})

/** 端内请求控制选项，不写入业务请求体。 */
interface RequestOptions extends CommonOptions {
    /** 取消本次请求的信号 */
    signal?: AbortSignal
    /** 自定义业务错误处理回调，例如展示导入失败明细 */
    onBusinessError?: (message: string) => void
}

/**
 * 向共享 API 提供 PC 请求层的查询与写入方法。
 *
 * @returns 已接入会话、错误处理和版本检测的客户端
 */
export function apiClient(): HttpClient {
    return {query, post}
}

/**
 * 使用 POST 发起只读查询，跳过重复写入检查及更新前的写入等待。
 *
 * @param url - 相对接口路径
 * @param data - 查询条件，默认空对象
 * @param options - 请求控制选项
 * @returns 保留业务码和分页等元数据的完整响应体
 */
export function query<T>(url: string, data: object = {}, options: RequestOptions = {}): Promise<T> {
    return guardRequest((): Promise<T> => service.post<T>(url, data, options).then((response: AxiosResponse<T>): T => response.data), false)
}

/** 当前尚未结束的写入标识，由接口路径和请求体组成。 */
const pendingWrites: Set<string> = new Set<string>()

/**
 * 使用 POST 提交写入，默认拦截路径和请求体均相同的在途提交。
 *
 * @param url - 相对接口路径
 * @param data - 已按接口筛选的写入参数
 * @param options - 可控制超时、防重、错误处理和取消
 * @returns 服务端业务响应体
 */
export async function post<T>(url: string, data: object = {}, options: RequestOptions = {}): Promise<T> {
    const key: string = options.repeatable ? '' : url + JSON.stringify(data)
    if (key && pendingWrites.has(key)) {
        const message: string = '数据正在处理，请勿重复提交'
        reportError(message)
        throw Object.assign(new Error(message), {notified: true})
    }
    if (key) pendingWrites.add(key)
    try {
        return await guardRequest((): Promise<T> => service.post<T>(url, data, options).then((response: AxiosResponse<T>): T => response.data))
    } finally {
        if (key) pendingWrites.delete(key)
    }
}

/**
 * 比对页面及存储中的令牌，换号时拒绝沿用旧页面的授权。
 *
 * @returns Bearer 请求头值，未登录时为 undefined
 */
function currentAuthorization(): string | undefined {
    const token: string | undefined = getToken()
    if (token && token !== useUserStore().token) {
        // 首次加载时由路由守卫处理，令牌被移除时保留原有的登录跳转目标。
        if (!isRelogin.show) location.reload()
        throw new axios.CanceledError('登录会话已变更')
    }
    return token ? 'Bearer ' + token : undefined
}

service.interceptors.request.use((config: InternalAxiosRequestConfig): InternalAxiosRequestConfig => {
    if (!(config as RequestOptions).anonymous) config.headers.Authorization = currentAuthorization()
    return config
})

/**
 * 校验 JSON 业务码，统一处理失效登录、业务警告与错误。
 *
 * @param data - 普通、分页或文件下载失败的 JSON 回执
 * @param showError - 处理常规业务错误的回调，默认展示错误提示
 * @returns 数字业务码为 200 时返回原响应，其余情况抛出已处理的异常
 */
export function checkResponse<T extends Pick<R<unknown>, 'code' | 'msg'> | Pick<PageRes<unknown>, 'code' | 'message'>>(data: T, showError: (message: string) => void = reportError): T {
    const code: number = data?.code
    if (code === SUCCESS_CODE) return data
    const msg: string = errorMessage(code, data && typeof data === 'object' && ('message' in data ? data.message : data.msg))
    if (code === UNAUTHORIZED_CODE) {
        if (!isRelogin.show && useUserStore().token) {
            isRelogin.show = true
            useUserStore().clearSession()
            ElMessageBox.confirm('登录状态已过期，您可以继续留在该页面，或者重新登录', '系统提示', {
                confirmButtonText: '重新登录',
                cancelButtonText: '取消',
                type: 'warning'
            }).then((): void => {
                isRelogin.show = false
                location.replace(import.meta.env.BASE_URL + 'login')
            }).catch((): void => {
                isRelogin.show = false
            })
        }
    } else if (code === WARNING_CODE) {
        ElMessage({message: msg, type: 'warning'})
    } else {
        showError(msg)
    }
    throw Object.assign(new Error(msg), {code, notified: true})
}

// 响应拦截器
service.interceptors.response.use((res: AxiosResponse<ApiResponse>): AxiosResponse<ApiResponse> => {
        const options: RequestOptions = res.config as RequestOptions
        if (!options.anonymous && res.config.headers.Authorization !== currentAuthorization()) {
            throw new axios.CanceledError('忽略旧会话的响应')
        }
        if (res.config.responseType === 'blob' || res.config.responseType === 'arraybuffer') {
            return res
        }
        if (res.config.url === '/logout' && res.data?.code === UNAUTHORIZED_CODE) return res
        checkResponse(res.data, options.silentError ? (): void => {} : options.onBusinessError ?? reportError)
        return res
    },
    (error: Error & {config?: RequestOptions}): Promise<never> => {
        if (axios.isCancel(error)) return Promise.reject(error)
        let {message}: typeof error = error
        if (message == "Network Error") {
            message = "后端接口连接异常"
        } else if (message.includes("timeout")) {
            message = "系统接口请求超时"
        } else if (message.includes("Request failed with status code")) {
            message = "系统接口" + message.slice(-3) + "异常"
        }
        if (!error.config?.silentError) reportError(message)
        return Promise.reject(Object.assign(error, {message, notified: !error.config?.silentError}))
    }
)

/**
 * 请求并保存导出文件、模板或通用附件，遇到 JSON 失败回执时展示提示。
 *
 * @param url - 下载接口路径，用户导入模板使用 /system/user/importTemplate
 * @param params - 导出筛选或下载参数，发送时移除 pageNum 和 pageSize
 * @param filename - 保存文件名，省略时读取 download-filename 响应头
 * @returns 下载响应处理完毕后完成，错误由下载逻辑统一提示
 */
export async function download(url: string, params: Partial<BasePageDto> & Record<string, unknown>, filename?: string): Promise<void> {
    const {pageNum, pageSize, ...data}: typeof params = params
    const loading: ReturnType<typeof ElLoading.service> = ElLoading.service({text: '正在下载数据，请稍候', customClass: 'admin-loading-mask'})
    try {
        const response: { data: Blob; headers: Record<string, string> } = await guardRequest<{data: Blob, headers: Record<string, string>}>(
            (): Promise<{ data: Blob; headers: Record<string, string> }> => service.post(url, data, {responseType: 'blob'}), false)
        if (blobValidate(response.data)) {
            saveAs(response.data, filename || decodeURIComponent(response.headers['download-filename']))
        } else {
            checkResponse(JSON.parse(await response.data.text()))
        }
    } catch (error: unknown) {
        if (axios.isCancel(error) || (error instanceof Error && 'notified' in error && error.notified)) return
        reportError('下载文件出现错误，请联系管理员！')
    } finally {
        loading.close()
    }
}
