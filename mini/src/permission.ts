import {getToken} from '@/utils/auth'

/** 未登录用户的默认跳转路径。 */
const loginPage: '/pages/login' = '/pages/login'
/** 无需登录即可访问的移动端页面路径。 */
const publicPages: string[] = ['/', loginPage, '/pages/register', '/pages/common/webview/index']

/**
 * 根据当前登录态选择应重定向的页面。
 *
 * @param url - 准备访问的页面地址
 * @returns 首页或登录页的路径，无需跳转时返回 undefined
 */
export function loginRedirect(url: string): '/pages/index' | '/pages/login' | undefined {
    const path: string = url.split('?')[0]
    if (getToken()) return path === '/' || path === loginPage ? '/pages/index' : undefined
    if (!publicPages.includes(path)) return loginPage
}

/**
 * 检查页面访问权限并执行必要的登录跳转。
 *
 * @param url - 待访问的页面地址
 * @returns 允许原导航继续时为 true
 */
export function checkLogin(url: string): boolean {
    const redirect: '/pages/index' | '/pages/login' | undefined = loginRedirect(url)
    if (!redirect) return true
    uni.reLaunch({url: redirect})
    return false
}

/** 需要登录检查的 uni-app 页面跳转方法名。 */
const guardedMethods: string[] = ['navigateTo', 'redirectTo', 'reLaunch', 'switchTab']
for (const method of guardedMethods) {
    uni.addInterceptor(method, {
        /**
         * 拦截页面跳转并检查登录状态。
         *
         * @param url - 待访问的页面地址
         * @returns 允许本次跳转时为 true
         */
        invoke: ({url}: {url: string}): boolean => checkLogin(url)
    })
}
