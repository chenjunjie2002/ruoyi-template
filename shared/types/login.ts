import type {SysUser} from './system/user'

// 登录响应
export interface LoginInfoResult {
    /** 令牌 */
    token: string
}

/** 用户信息响应 */
export interface UserInfoResult {
    /** 用户信息 */
    user: SysUser & {userId: string, userName: string}
    /** 角色数据 */
    roles: string[]
    /** 权限数据 */
    permissions: string[]
    pwdChrtype: string
    /** 初始密码是否提醒修改 */
    isDefaultModifyPwd?: boolean
    /** 密码是否过期 */
    isPasswordExpired?: boolean
}

/** 当验证码关闭时，服务端只设置开关。 */
export type CaptchaInfoResult =
    | { captchaEnabled: false, img?: null, uuid?: null }
    | { captchaEnabled: true, img: string, uuid: string }

export interface Credentials {
    username: string
    password: string
    code: string
    uuid: string
}
