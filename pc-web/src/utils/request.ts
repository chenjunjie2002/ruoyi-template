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

// 是否显示重新登录
export let isRelogin: { show: boolean } = {show: false}

// 创建axios实例
const service: AxiosInstance = axios.create({
    // axios中请求配置有baseURL选项，表示请求URL公共部分
    baseURL: import.meta.env.VITE_APP_BASE_API,
    // 超时
    timeout: REQUEST_TIMEOUT,
    headers: {'Content-Type': 'application/json;charset=utf-8'}
})

interface RequestOptions extends CommonOptions {
    signal?: AbortSignal
    onBusinessError?: (message: string) => void
}

export function apiClient(): HttpClient {
    return {query, post}
}

// 查询与写入都使用 POST。只有写操作参与防重和版本切换前的等待。
export function query<T>(url: string, data: object = {}, options: RequestOptions = {}): Promise<T> {
    return guardRequest((): Promise<T> => service.post<T>(url, data, options).then((response: AxiosResponse<T>): T => response.data), false)
}

const pendingWrites: Set<string> = new Set<string>()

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

// 页面权限属于初始化时的会话。另一窗口换号后，先重新加载权限，阻止旧页面代新账号提交。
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

// 普通 JSON、导入回执和下载失败回执共用同一判断。未提供 code 不能判定写入成功。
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

// 导出复用列表的筛选条件，不传分页字段。通用文件的名称由服务端提供。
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
