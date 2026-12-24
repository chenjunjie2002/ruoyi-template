import request from '@/utils/request'
import type {R, CaptchaInfoResult, LoginInfoResult, RegisterForm, UserInfoResult} from '@/types'

// 登录方法
export function login(username: string, password: string, code: string, uuid: string): Promise<R<LoginInfoResult>> {
    const data = {
        username,
        password,
        code,
        uuid
    }
    return request({
        url: '/login',
        headers: {
            isToken: false,
            repeatSubmit: false
        },
        method: 'post',
        data: data
    })
}

// 注册方法
export function register({username, password, code, uuid}: RegisterForm): Promise<R> {
    return request({
        url: '/register',
        headers: {
            isToken: false
        },
        method: 'post',
        data: {username, password, code, uuid}
    })
}

// 获取用户详细信息
export function getInfo(): Promise<R<UserInfoResult>> {
    return request({
        url: '/getInfo',
        method: 'get'
    })
}

// 解锁屏幕
export function unlockScreen(password: string): Promise<R> {
    return request({
        url: '/unlockscreen',
        method: 'post',
        data: {password}
    })
}

// 退出方法
export function logout(): Promise<R> {
    return request({
        url: '/logout',
        method: 'post'
    })
}

// 获取验证码
export function getCodeImg(): Promise<R<CaptchaInfoResult>> {
    return request({
        url: '/captchaImage',
        headers: {
            isToken: false
        },
        method: 'get',
        timeout: 20000
    })
}
