import {guardRequest} from './version'
import config from '@/config'
import {getToken} from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import {useUserStore} from '@/store/modules/user'
import {tansParams, toast} from '@/utils/common'

const timeout = 10000

export default function request(options) {
    return guardRequest(() => send(options), options.method || 'get')
}

async function send(options) {
    const token = options.headers?.isToken === false ? '' : getToken()
    const header = {...options.header}
    if (token) header.Authorization = 'Bearer ' + token
    const params = options.params && tansParams(options.params).slice(0, -1)
    const url = config.baseUrl + options.url + (params ? '?' + params : '')
    let response
    try {
        response = await uni.request({
            url,
            method: (options.method || 'get').toUpperCase(),
            timeout: options.timeout || timeout,
            data: options.data,
            header,
            dataType: 'json'
        })
    } catch (error) {
        const message = error.errMsg || error.message || ''
        toast(message.includes('timeout') ? '系统接口请求超时' : '后端接口连接异常')
        throw error
    }
    const {data, statusCode} = response
    const code = statusCode === 200 ? data?.code : statusCode
    if (code === 200) return data

    const message = errorCode[code] || data?.msg || errorCode.default
    // 失效会话在本地清除，避免再次请求需要登录的接口。
    if (code === 401 && token && token === getToken()) {
        useUserStore().clearSession()
        uni.reLaunch({url: '/pages/login'})
    }
    toast(message)
    throw new Error(message)
}
