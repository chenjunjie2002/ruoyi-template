import type {Credentials} from '@shared/types/login'
export type * from '@shared/types/login'

export interface RegisterForm extends Credentials {
    confirmPassword: string
}

export interface LoginForm extends Credentials {
    rememberMe?: boolean | string
}
