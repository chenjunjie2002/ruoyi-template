import type {Credentials} from '@shared/types/login'
export type * from '@shared/types/login'

/** 注册表单，确认密码仅供客户端校验。 */
export interface RegisterForm extends Credentials {
    /** 用于校验两次输入是否一致，不随注册请求提交 */
    confirmPassword: string
}

/** 登录表单，记住账号的选择仅用于客户端存储。 */
export interface LoginForm extends Credentials {
    /** 是否在客户端记住账号，不随登录请求提交 */
    rememberMe?: boolean | string
}
