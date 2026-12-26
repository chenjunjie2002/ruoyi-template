import {getToken} from '@/utils/auth'

const loginPage = '/pages/login'
const publicPages = ['/', loginPage, '/pages/register', '/pages/common/webview/index']

export function loginRedirect(url: string) {
    const path = url.split('?')[0]
    if (getToken()) return path === '/' || path === loginPage ? '/pages/index' : undefined
    if (!publicPages.includes(path)) return loginPage
}

export function checkLogin(url: string) {
    const redirect = loginRedirect(url)
    if (!redirect) return true
    uni.reLaunch({url: redirect})
    return false
}

for (const method of ['navigateTo', 'redirectTo', 'reLaunch', 'switchTab']) {
    uni.addInterceptor(method, {
        invoke: ({url}: {url: string}) => checkLogin(url)
    })
}
