import {getToken} from '@/utils/auth'

const loginPage = '/pages/login'
const publicPages = [loginPage, '/pages/register', '/pages/common/webview/index']

export function checkLogin(url: string) {
    const path = url.split('?')[0]
    if (!getToken() && !publicPages.includes(path)) {
        uni.reLaunch({url: loginPage})
        return false
    }
    if (getToken() && path === loginPage) {
        uni.reLaunch({url: '/pages/index'})
        return false
    }
    return true
}

for (const method of ['navigateTo', 'redirectTo', 'reLaunch', 'switchTab']) {
    uni.addInterceptor(method, {
        invoke: ({url}: { url: string }) => checkLogin(url)
    })
}
