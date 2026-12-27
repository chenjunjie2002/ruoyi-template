import {post, query} from '@/utils/request'
import type {R, CaptchaInfoResult, LoginInfoResult, RegisterForm, UserInfoResult} from '@/types'

// 登录方法
export function login(username: string, password: string, code: string, uuid: string): Promise<R<LoginInfoResult>> {
    const data: { username: string; password: string; code: string; uuid: string } = {
        username,
        password,
        code,
        uuid
    }
    return post<R<LoginInfoResult>>('/login', data, {anonymous: true, repeatable: true})
}

// 注册方法
export function register({username, password, code, uuid}: RegisterForm): Promise<R> {
    return post<R>('/register', {username, password, code, uuid}, {anonymous: true})
}

// 获取用户详细信息
export function getInfo(): Promise<R<UserInfoResult>> {
    return query<R<UserInfoResult>>('/getInfo')
}

// 解锁屏幕
export function unlockScreen(password: string): Promise<R> {
    return post<R>('/unlockscreen', {password})
}

// 退出方法
export function logout(): Promise<R> {
    return post<R>('/logout')
}

// 获取验证码
export function getCodeImg(): Promise<R<CaptchaInfoResult>> {
    return query<R<CaptchaInfoResult>>('/captchaImage', {}, {anonymous: true, timeout: 20000})
}
