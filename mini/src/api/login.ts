import request from '@/utils/request'

export interface Credentials {
    username: string
    password: string
    code: string
    uuid: string
}

export interface LoginInfo {
    user: { userId: string; userName: string; avatar?: string }
    roles: string[]
    permissions: string[]
}

export interface MenuRoute {
    hidden: boolean
    component: string
    children?: MenuRoute[]
    meta: { title: string }
}

export function login(data: Credentials) {
    return request<{ token: string }>({url: '/login', anonymous: true, data})
}

export function register(data: Credentials) {
    return request({url: '/register', anonymous: true, data})
}

export function getInfo() {
    return request<LoginInfo>({url: '/getInfo'})
}

export function logout() {
    return request({url: '/logout'})
}

export function getCodeImg() {
    return request<{ captchaEnabled: boolean; img: string; uuid: string }>({
        url: '/captchaImage',
        anonymous: true,
        timeout: 20000
    })
}

export function getRouters() {
    return request<MenuRoute[]>({url: '/getRouters'})
}
