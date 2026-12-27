import type {HttpClient} from './client'
import type {
    R,
    LoginInfoResult,
    UserInfoResult,
    CaptchaInfoResult,
    Credentials,
    RouterVo
} from '../types'
import {CAPTCHA_TIMEOUT} from '../constants/request'

export interface LoginApi {
    login(data: Credentials): Promise<R<LoginInfoResult>>
    register(data: Credentials): Promise<R<void>>
    getInfo(): Promise<R<UserInfoResult>>
    logout(): Promise<R<void>>
    getCodeImg(): Promise<R<CaptchaInfoResult>>
    getRouters(): Promise<R<RouterVo[]>>
}

export function createLoginApi(http: HttpClient): LoginApi {
    return {
        // 登录方法
        login({username, password, code, uuid}: Credentials): Promise<R<LoginInfoResult>> {
            return http.post<R<LoginInfoResult>>('/login', {username, password, code, uuid}, {anonymous: true, repeatable: true})
        },

        // 注册方法
        register({username, password, code, uuid}: Credentials): Promise<R<void>> {
            return http.post<R<void>>('/register', {username, password, code, uuid}, {anonymous: true})
        },

        // 获取用户详细信息
        getInfo(): Promise<R<UserInfoResult>> {
            return http.query<R<UserInfoResult>>('/getInfo')
        },

        // 退出方法
        logout(): Promise<R<void>> {
            return http.post<R<void>>('/logout')
        },

        // 获取验证码
        getCodeImg(): Promise<R<CaptchaInfoResult>> {
            return http.query<R<CaptchaInfoResult>>('/captchaImage', {}, {anonymous: true, timeout: CAPTCHA_TIMEOUT})
        },

        getRouters(): Promise<R<RouterVo[]>> {
            return http.query<R<RouterVo[]>>('/getRouters')
        }
    }
}
