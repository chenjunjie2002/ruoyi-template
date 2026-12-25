import {guardRequest} from './version'
import config from '@/config'
import {getToken} from '@/utils/auth'
import {SUCCESS_CODE, UNAUTHORIZED_CODE, errorMessage} from '@shared/error-code.js'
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
        if (!options.silentError) toast(message.includes('timeout') ? '系统接口请求超时' : '后端接口连接异常')
        throw Object.assign(error, {notified: !options.silentError})
    }
    const {data, statusCode} = response
    const code = statusCode === 200 ? data?.code : statusCode
    if (code === SUCCESS_CODE) return data

    const message = errorMessage(code, data?.msg)
    // 失效会话在本地清除，避免再次请求需要登录的接口。
    if (code === UNAUTHORIZED_CODE && token && token === getToken()) {
        useUserStore().clearSession()
        // #ifdef MP-WEIXIN
        wx.disableAlertBeforeUnload?.()
        // #endif
        uni.reLaunch({url: '/pages/login'})
    }
    const notified = !options.silentError || code === UNAUTHORIZED_CODE
    if (notified) toast(message)
    throw Object.assign(new Error(message), {code, notified})
}
