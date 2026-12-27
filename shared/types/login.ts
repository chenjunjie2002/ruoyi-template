import type {SysUser} from './system/user'

/** 登录成功后签发的会话凭据。 */
export interface LoginInfoResult {
    /** 当前会话的令牌，请求层添加 Bearer 前缀 */
    token: string
}

/** 当前账号资料、角色权限及密码修改提醒。 */
export interface UserInfoResult {
    /** 当前登录用户，包含字符串编号和账号 */
    user: SysUser & {
        /** 用户编号 */
        userId: string,
        /** 用户账号 */
        userName: string
    }
    /**
     * 已授权的角色标识列表
     *
     * @see [ADMIN_ROLE](../constants/auth.ts)
     */
    roles: string[]
    /**
     * 当前用户拥有的操作权限标识
     *
     * @see [ALL_PERMISSIONS](../constants/auth.ts)
     */
    permissions: string[]
    /**
     * 密码字符策略，0 默认，1 纯数字，2 纯字母，3 字母加数字，4 另需特殊字符
     *
     * @see [PWD_RULES](../../pc-web/src/utils/passwordRule.ts)
     * @see [PasswordRule.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/PasswordRule.java)
     */
    pwdChrtype: string
    /** 初始密码是否提醒修改 */
    isDefaultModifyPwd?: boolean
    /** 密码是否过期 */
    isPasswordExpired?: boolean
}

/** 图形验证码响应。先检查 captchaEnabled，开启时才读取图片与标识。 */
export type CaptchaInfoResult =
    | {
        /** 是否需要同时提交图片答案和验证码标识 */
        captchaEnabled: false,
        /** 验证码关闭时无图片数据 */
        img?: null,
        /** 验证码关闭时无验证码标识 */
        uuid?: null
    }
    | {
        /** 是否需要同时提交图片答案和验证码标识 */
        captchaEnabled: true,
        /** Base64 编码的验证码图片 */
        img: string,
        /** 登录或注册时随答案提交的一次性验证码标识 */
        uuid: string
    }

/** 登录和注册共用凭据，验证码关闭时可将 code 和 uuid 置为空字符串。 */
export interface Credentials {
    /** 登录或注册账号 */
    username: string
    /** 用户填写的登录密码 */
    password: string
    /** 验证码开启时填写的图片答案 */
    code: string
    /** 本次验证码对应的标识，与 code 配对提交 */
    uuid: string
}
