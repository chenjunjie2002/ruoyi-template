import {getToken} from '@/utils/auth'

const loginPage: '/pages/login' = '/pages/login'
const publicPages: string[] = ['/', loginPage, '/pages/register', '/pages/common/webview/index']

export function loginRedirect(url: string): '/pages/index' | '/pages/login' | undefined {
    const path: string = url.split('?')[0]
    if (getToken()) return path === '/' || path === loginPage ? '/pages/index' : undefined
    if (!publicPages.includes(path)) return loginPage
}

export function checkLogin(url: string): boolean {
    const redirect: '/pages/index' | '/pages/login' | undefined = loginRedirect(url)
    if (!redirect) return true
    uni.reLaunch({url: redirect})
    return false
}

const guardedMethods: string[] = ['navigateTo', 'redirectTo', 'reLaunch', 'switchTab']
for (const method of guardedMethods) {
    uni.addInterceptor(method, {
        invoke: ({url}: {url: string}): boolean => checkLogin(url)
    })
}
