import {reportError} from '@/plugins/modal'
import {guardRequest} from '@/utils/version'
import axios from 'axios'
import {ElLoading, ElMessage, ElMessageBox} from 'element-plus'
import {getToken} from '@/utils/auth'
import {errorMessage, SUCCESS_CODE, UNAUTHORIZED_CODE, WARNING_CODE} from '@shared/error-code.js'
import type {R} from '@/types/api/common'
import {blobValidate, tansParams} from '@/utils/ruoyi'
import cache from '@/plugins/cache'
import {saveAs} from 'file-saver'
import useUserStore from '@/store/modules/user'

// 是否显示重新登录
export let isRelogin = {show: false}

// 创建axios实例
const service = axios.create({
    // axios中请求配置有baseURL选项，表示请求URL公共部分
    baseURL: import.meta.env.VITE_APP_BASE_API,
    // 超时
    timeout: 10000,
    headers: {'Content-Type': 'application/json;charset=utf-8'}
})

const adapter = axios.getAdapter(service.defaults.adapter!)
service.defaults.adapter = (config: {method?: string}) => guardRequest(() => adapter(config), config.method)

// request拦截器
service.interceptors.request.use((config: any) => {
    // 是否需要设置 token
    const isToken = (config.headers || {}).isToken === false
    // 是否需要防止数据重复提交
    const isRepeatSubmit = (config.headers || {}).repeatSubmit === false
    // 间隔时间(ms)，小于此时间视为重复提交
    const interval = (config.headers || {}).interval || 1000
    if (getToken() && !isToken) {
        config.headers['Authorization'] = 'Bearer ' + getToken() // 让每个请求携带自定义token 请根据实际情况自行修改
    }
    // get请求映射params参数
    if (config.method === 'get' && config.params) {
        let url = config.url + '?' + tansParams(config.params)
        url = url.slice(0, -1)
        config.params = {}
        config.url = url
    }
    if (!isRepeatSubmit && (config.method === 'post' || config.method === 'put')) {
        const requestObj = {
            url: config.url,
            data: typeof config.data === 'object' ? JSON.stringify(config.data) : config.data,
            time: new Date().getTime()
        }
        const requestSize = Object.keys(JSON.stringify(requestObj)).length // 请求数据大小
        const limitSize = 5 * 1024 * 1024 // 限制存放数据5M
        if (requestSize >= limitSize) {
            console.warn(`[${config.url}]: ` + '请求数据大小超出允许的5M限制，无法进行防重复提交验证。')
            return config
        }
        const sessionObj = cache.session.getJSON('sessionObj')
        if (sessionObj === undefined || sessionObj === null || sessionObj === '') {
            cache.session.setJSON('sessionObj', requestObj)
        } else {
            const s_url = sessionObj.url                // 请求地址
            const s_data = sessionObj.data              // 请求数据
            const s_time = sessionObj.time              // 请求时间
            if (s_data === requestObj.data && requestObj.time - s_time < interval && s_url === requestObj.url) {
                const message = '数据正在处理，请勿重复提交'
                console.warn(`[${s_url}]: ` + message)
                return Promise.reject(new Error(message))
            } else {
                cache.session.setJSON('sessionObj', requestObj)
            }
        }
    }
    return config
}, (error: any) => {
    console.error(error)
    return Promise.reject(error)
})

// 普通 JSON、导入回执和下载失败回执共用同一判断。未提供 code 不能判定写入成功。
export function checkResponse<T extends Pick<R, 'code' | 'msg'>>(data: T, showError = reportError): T {
    const code = data?.code
    if (code === SUCCESS_CODE) return data
    const msg = errorMessage(code, data?.msg)
    if (code === UNAUTHORIZED_CODE) {
        if (!isRelogin.show) {
            isRelogin.show = true
            ElMessageBox.confirm('登录状态已过期，您可以继续留在该页面，或者重新登录', '系统提示', {
                confirmButtonText: '重新登录',
                cancelButtonText: '取消',
                type: 'warning'
            }).then(() => {
                isRelogin.show = false
                useUserStore().logOut().then(() => {
                    location.href = import.meta.env.BASE_URL + 'index'
                })
            }).catch(() => {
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
service.interceptors.response.use((res: any) => {
        if (res.request?.responseType === 'blob' || res.request?.responseType === 'arraybuffer') {
            return res.data
        }
        return checkResponse(res.data, res.config?.silentError ? () => {} : reportError)
    },
    (error: any) => {
        if (axios.isCancel(error)) return Promise.reject(error)
        console.error(error)
        let {message} = error
        if (message == "Network Error") {
            message = "后端接口连接异常"
        } else if (message.includes("timeout")) {
            message = "系统接口请求超时"
        } else if (message.includes("Request failed with status code")) {
            message = "系统接口" + message.slice(-3) + "异常"
        }
        if (!error.config?.silentError) reportError(message)
        return Promise.reject(Object.assign(error, {notified: !error.config?.silentError}))
    }
)

// 通用下载方法
export function download(url: string, params: any, filename: string, config?: any) {
    const loadingInstance = ElLoading.service({text: "正在下载数据，请稍候", customClass: "admin-loading-mask",})
    return service.post(url, params, {
        transformRequest: [(params: any) => {
            return tansParams(params)
        }],
        headers: {'Content-Type': 'application/x-www-form-urlencoded'},
        responseType: 'blob',
        ...config
    }).then(async (data: any) => {
        const isBlob = blobValidate(data)
        if (isBlob) {
            const blob = new Blob([data])
            saveAs(blob, filename)
        } else {
            checkResponse(JSON.parse(await data.text()))
        }
    }).catch((r: any) => {
        if (r?.notified || axios.isCancel(r)) return
        console.error(r)
        reportError('下载文件出现错误，请联系管理员！')
    }).finally(() => {
        loadingInstance.close()
    })
}

export default service
