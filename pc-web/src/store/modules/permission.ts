import type {ToRefs} from 'vue'
import type {RouteRecordRaw, RouteComponent} from 'vue-router'
import type {SetupStoreDefinition} from 'pinia'
import type {R, AppRoute, RouterVo} from '@/types'
import auth from '@/plugins/auth'
import router, {constantRoutes, dynamicRoutes} from '@/router'
import {getRouters} from '@/api/menu'
import {isMenuQuery} from '@shared/ui-fields'
import Layout from '@/layout/index.vue'
import ParentView from '@/components/ParentView/index.vue'
import InnerLink from '@/layout/components/InnerLink/index.vue'

// 将排除条件写在同一条 glob 内，避免 Vite 6 在新增、删除页面时漏掉路由更新。
const modules: Record<string, () => Promise<{ default: RouteComponent }>> = import.meta.glob<{default: RouteComponent}>('/src/views/!(tool/build/**).vue')

type PermissionState = Record<'routes' | 'addRoutes' | 'defaultRoutes' | 'topbarRouters' | 'sidebarRouters', AppRoute[]>

type PermissionSetup = ToRefs<PermissionState> & {
    setSidebarRouters(routes: AppRoute[]): void
    generateRoutes(): Promise<AppRoute[]>
}

const usePermissionStore: SetupStoreDefinition<'permission', PermissionSetup> = defineStore<'permission', PermissionSetup>('permission', (): PermissionSetup => {
    const state: PermissionState = reactive<PermissionState>({
        routes: [] as AppRoute[],
        addRoutes: [] as AppRoute[],
        defaultRoutes: [] as AppRoute[],
        topbarRouters: [] as AppRoute[],
        sidebarRouters: [] as AppRoute[]
    })

    function setSidebarRouters(routes: AppRoute[]): void {
        state.sidebarRouters = routes
    }

    async function generateRoutes(): Promise<AppRoute[]> {
        const {data}: R<RouterVo[]> = await getRouters()
        const sidebarRoutes: AppRoute[] = filterAsyncRouter(structuredClone(data))
        const rewriteRoutes: AppRoute[] = filterAsyncRouter(structuredClone(data), true)
        const topbarRoutes: AppRoute[] = filterAsyncRouter(data)
        for (const route of filterDynamicRoutes(dynamicRoutes)) router.addRoute(route as RouteRecordRaw)
        state.addRoutes = rewriteRoutes
        state.routes = constantRoutes.concat(rewriteRoutes)
        setSidebarRouters(constantRoutes.concat(sidebarRoutes))
        state.defaultRoutes = constantRoutes.concat(sidebarRoutes)
        state.topbarRouters = topbarRoutes
        return rewriteRoutes
    }

    return {...toRefs(state), setSidebarRouters, generateRoutes}
})

// 遍历后台传来的路由字符串，转换为组件对象
function filterAsyncRouter(asyncRouterMap: RouterVo[], type: boolean = false): AppRoute[] {
    const routes: AppRoute[] = []
    for (const route of asyncRouterMap) {
        // 一条路由参数配置异常时仍可打开导航及菜单管理页进行修正。
        if (route.query && (!isMenuQuery(route.query) || !route.query.trim())) delete route.query
        if (/^tool\/(gen|build)\//.test(route.component ?? '')) continue
        if (route.path === '/tool' && route.component === 'Layout' && !route.children?.length) continue
        if (type && route.children) {
            route.children = filterChildren(route.children)
        }
        const component: AppRoute['component'] = !route.component ? undefined
            : route.component === 'Layout' ? Layout
            : route.component === 'ParentView' ? ParentView
            : route.component === 'InnerLink' ? InnerLink
            : loadView(route.component)
        const {children, path, meta, ...rest}: RouterVo = route
        const resolved: AppRoute = {...rest, path, component, meta: meta && {...meta}}
        if (children?.length) {
            resolved.children = filterAsyncRouter(children, type)
            if (!resolved.children.length) continue
        } else {
            delete resolved.redirect
        }
        routes.push(resolved)
    }
    return routes
}

function filterChildren(childrenMap: RouterVo[], lastRouter?: RouterVo): RouterVo[] {
    let children: RouterVo[] = []
    childrenMap.forEach((el: RouterVo): void => {
        el.path = lastRouter ? lastRouter.path + '/' + el.path : el.path
        if (el.children && el.children.length && el.component === 'ParentView') {
            children = children.concat(filterChildren(el.children, el))
        } else {
            children.push(el)
        }
    })
    return children
}

// 动态路由遍历，验证是否具备权限
export function filterDynamicRoutes(routes: AppRoute[]): AppRoute[] {
    const res: AppRoute[] = []
    routes.forEach((route: AppRoute): void => {
        if (route.permissions) {
            if (auth.hasPermiOr(route.permissions)) {
                res.push(route)
            }
        } else if (route.roles) {
            if (auth.hasRoleOr(route.roles)) {
                res.push(route)
            }
        }
    })
    return res
}

export const loadView: (view: string) => () => Promise<{ default: RouteComponent }> = (view: string): () => Promise<{ default: RouteComponent }> => {
    return modules[`/src/views/${view}.vue`] ?? modules['/src/views/error/404.vue']
}

export default usePermissionStore
