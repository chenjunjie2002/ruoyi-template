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

/** 登录、注册和会话的跨端调用接口。 */
export interface LoginApi {
    /**
     * 账号登录。 `POST /login`
     * 验证码开启时，先调用 /captchaImage，将答案和同一张图片的 uuid 一起提交。
     *
     * @param data - 账号、密码及验证码信息
     * @returns 登录令牌，后续请求通过 Authorization 请求头携带
     */
    login(data: Credentials): Promise<R<LoginInfoResult>>
    /**
     * 注册账号。 `POST /register`
     * 系统须开放注册。验证码开启时，提交 /captchaImage 返回的 uuid 和图片答案。
     *
     * @param data - 新账号、密码及验证码信息
     * @returns 注册结果，成功后需另行登录
     */
    register(data: Credentials): Promise<R<void>>
    /**
     * 获取当前用户信息。 `POST /getInfo`
     * 刷新会话权限并获取密码修改提醒。
     *
     * @returns 用户资料、角色标识、权限标识及密码提醒
     */
    getInfo(): Promise<R<UserInfoResult>>
    /**
     * 退出登录。 `POST /logout`
     * 撤销当前请求携带的令牌并记录退出事件。
     *
     * @returns 退出结果，msg 为退出提示
     */
    logout(): Promise<R<void>>
    /**
     * 获取图形验证码。 `POST /captchaImage`
     * 关闭验证码时只需读取开关。开启时图片与 uuid 配对使用，有效期为 2 分钟。
     *
     * @returns 验证码开关及启用时生成的图片和标识
     */
    getCodeImg(): Promise<R<CaptchaInfoResult>>
    /**
     * 获取当前用户路由。 `POST /getRouters`
     * 按当前账号可访问的菜单构建前端路由树。
     *
     * @returns 包含子路由和显示配置的路由列表
     */
    getRouters(): Promise<R<RouterVo[]>>
    /**
     * 解锁当前会话。 `POST /unlockscreen`
     * 校验已登录用户的密码，登录失效时需要重新登录。
     *
     * @param password - 当前账号的登录密码
     * @returns 解锁结果，data 为空
     */
    unlockScreen(password: string): Promise<R<void>>
}

/**
 * 将登录、注册和会话接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的登录、注册和会话接口
 */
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
        },

        unlockScreen(password: string): Promise<R<void>> {
            return http.post<R<void>>('/unlockscreen', {password})
        }
    }
}
