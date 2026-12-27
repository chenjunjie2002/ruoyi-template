import request, {type R} from '@/utils/request'

export interface Credentials {
    username: string
    password: string
    code: string
    uuid: string
}

export interface Captcha {
    captchaEnabled: boolean
    img: string
    uuid: string
}

export interface LoginInfo {
    user: {userId: string; userName: string; avatar?: string}
    roles: string[]
    permissions: string[]
}

export interface MenuRoute {
    hidden: boolean
    component: string
    children?: MenuRoute[]
    meta: {title: string}
}

export function login(data: Credentials): Promise<R<{ token: string }>> {
    return request<{token: string}>({url: '/login', anonymous: true, data})
}

export function register(data: Credentials): Promise<R<void>> {
    return request<void>({url: '/register', anonymous: true, data})
}

export function getInfo(): Promise<R<LoginInfo>> {
    return request<LoginInfo>({url: '/getInfo'})
}

export function logout(): Promise<R<void>> {
    return request<void>({url: '/logout'})
}

export function getCodeImg(): Promise<R<Captcha>> {
    return request<Captcha>({
        url: '/captchaImage',
        anonymous: true,
        timeout: 20000
    })
}

export function getRouters(): Promise<R<MenuRoute[]>> {
    return request<MenuRoute[]>({url: '/getRouters'})
}
