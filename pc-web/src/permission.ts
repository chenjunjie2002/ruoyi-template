import type {RouteRecordRaw, RouteLocationRaw, RouteLocationNormalizedGeneric, RouteLocationNormalizedLoadedGeneric} from 'vue-router'
import type {AppRoute} from '@/types'
import router from './router'
import {ElMessage} from 'element-plus'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import {getToken} from '@/utils/auth'
import {isHttp, isPathMatch} from '@/utils/validate'
import {isRelogin} from '@/utils/request'
import useUserStore from '@/store/modules/user'
import useLockStore from '@/store/modules/lock'
import useSettingsStore from '@/store/modules/settings'
import usePermissionStore from '@/store/modules/permission'

NProgress.configure({showSpinner: false})

/** PC 路由守卫允许匿名访问的地址。 */
const whiteList: string[] = ['/login', '/register']

/**
 * 按公开路由规则匹配访问路径。
 *
 * @param path - 当前路由路径
 * @returns 无需登录即可访问时为 true
 */
const isWhiteList: (path: string) => boolean = (path: string): boolean => {
    return whiteList.some((pattern: string): boolean => isPathMatch(pattern, path))
}

router.beforeEach(async (to: RouteLocationNormalizedGeneric, _from: RouteLocationNormalizedLoadedGeneric): Promise<boolean | RouteLocationRaw> => {
    NProgress.start()
    const token: string | undefined = getToken()
    if (token) {
        const user: ReturnType<typeof useUserStore> = useUserStore()
        if (token !== user.token) {
            location.reload()
            return false
        }
        to.meta.title && useSettingsStore().setTitle(to.meta.title as string)
        const isLock: boolean = useLockStore().isLock
        if (to.path === '/login') {
            NProgress.done()
            return {path: '/'}
        }
        if (isWhiteList(to.path)) {
            return true
        }
        if (isLock && to.path !== '/lock') {
            NProgress.done()
            return {path: '/lock'}
        }
        if (!isLock && to.path === '/lock') {
            NProgress.done()
            return {path: '/'}
        }
        if (user.roles.length === 0) {
            isRelogin.show = true
            try {
                // 拉取user_info信息
                await user.getInfo()
                // 根据roles权限生成可访问的路由
                const accessRoutes: AppRoute[] = await usePermissionStore().generateRoutes()
                accessRoutes.forEach((route: AppRoute): void => {
                    if (!isHttp(route.path)) {
                        router.addRoute(route as RouteRecordRaw)
                    }
                })
                // 重新导航到目标路由，确保动态路由已注册
                return {...to, replace: true}
            } catch (err: unknown) {
                if (token !== getToken() || token !== user.token) {
                    location.reload()
                    return false
                }
                user.clearSession()
                if (!(err instanceof Error && 'notified' in err)) {
                    ElMessage.error(err instanceof Error ? err.message : String(err))
                }
                return {path: '/login', query: {redirect: to.fullPath}, replace: true}
            } finally {
                isRelogin.show = false
            }
        }
        return true
    } else {
        // 没有token
        if (isWhiteList(to.path)) {
            // 在免登录白名单，直接进入
            return true
        }
        NProgress.done()
        const login: { path: string; query: { redirect: string }; replace: boolean } = {path: '/login', query: {redirect: to.fullPath}, replace: true}
        // 会话在操作中失效时，重新进入登录页需卸载上一账号的动态路由和页面缓存。
        if (usePermissionStore().routes.length) {
            location.replace(router.resolve(login).href)
            return false
        }
        return login
    }
})

router.afterEach((): void => {
    NProgress.done()
})
