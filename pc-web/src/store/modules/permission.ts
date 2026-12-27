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
/** 可用于后台菜单映射的 PC 页面组件加载函数表。 */
const modules: Record<string, () => Promise<{ default: RouteComponent }>> = import.meta.glob<{default: RouteComponent}>('/src/views/!(tool/build/**).vue')

/** 当前账号获准访问的页面和各导航区域的路由列表。 */
type PermissionState = Record<'routes' | 'addRoutes' | 'defaultRoutes' | 'topbarRouters' | 'sidebarRouters', AppRoute[]>

/** PC 路由状态与菜单生成方法。 */
type PermissionSetup = ToRefs<PermissionState> & {
    /**
     * 更新侧栏菜单使用的路由列表。
     *
     * @param routes - 允许在侧栏展示的路由
     */
    setSidebarRouters(routes: AppRoute[]): void
    /**
     * 请求当前用户的菜单树，生成导航项并注册本地授权路由。
     *
     * @returns 可加入路由器的动态页面列表
     */
    generateRoutes(): Promise<AppRoute[]>
}

/** 管理当前会话按权限动态生成的路由和菜单。 */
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
/**
 * 将后台路由标识解析为本地布局和页面组件，过滤不可用节点。
 *
 * @param asyncRouterMap - 后端菜单接口返回的路由树
 * @param type - 是否展开用于注册路由的中间层级
 * @returns 可用于渲染或注册的页面路由
 */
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

/**
 * 展开中间布局节点并补全下级路由路径。
 *
 * @param childrenMap - 当前层路由节点
 * @param lastRouter - 需要拼接路径的上级节点
 * @returns 合并中间层级后的路由列表
 */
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
/**
 * 按当前用户的权限或角色筛选本地动态页面。
 *
 * @param routes - 待筛选的本地路由
 * @returns 当前账号可访问的动态页面
 */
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

/**
 * 按菜单组件路径解析 PC 页面。
 *
 * @param view - 相对 views 目录的组件路径，不含扩展名
 * @returns 目标页面的异步加载函数，未注册时使用 404 页面
 */
export const loadView: (view: string) => () => Promise<{ default: RouteComponent }> = (view: string): () => Promise<{ default: RouteComponent }> => {
    return modules[`/src/views/${view}.vue`] ?? modules['/src/views/error/404.vue']
}

export default usePermissionStore
