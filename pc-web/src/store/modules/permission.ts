import auth from '@/plugins/auth'
import router, {constantRoutes, dynamicRoutes} from '@/router'
import {getRouters} from '@/api/menu'
import {isMenuQuery} from '@shared/ui-fields'
import Layout from '@/layout/index.vue'
import ParentView from '@/components/ParentView/index.vue'
import InnerLink from '@/layout/components/InnerLink/index.vue'

// 将排除条件写在同一条 glob 内，避免 Vite 6 在新增、删除页面时漏掉路由更新。
const modules = import.meta.glob('/src/views/!(tool/build/**).vue')

const usePermissionStore = defineStore('permission', () => {
    const state = reactive({
        routes: [] as any[],
        addRoutes: [] as any[],
        defaultRoutes: [] as any[],
        topbarRouters: [] as any[],
        sidebarRouters: [] as any[]
    })

    function setSidebarRouters(routes: any[]) {
        state.sidebarRouters = routes
    }

    async function generateRoutes() {
        const {data} = await getRouters()
        const sidebarRoutes = filterAsyncRouter(structuredClone(data))
        const rewriteRoutes = filterAsyncRouter(structuredClone(data), false, true)
        const topbarRoutes = filterAsyncRouter(data)
        for (const route of filterDynamicRoutes(dynamicRoutes)) router.addRoute(route)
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
function filterAsyncRouter(asyncRouterMap: any[], lastRouter = false, type = false) {
    return asyncRouterMap.filter(route => {
        // 一条路由参数配置异常时仍可打开导航及菜单管理页进行修正。
        if (route.query && (!isMenuQuery(route.query) || !route.query.trim())) delete route.query
        if (/^tool\/(gen|build)\//.test(route.component)) return false
        if (route.path === '/tool' && route.component === 'Layout' && !route.children?.length) return false
        if (type && route.children) {
            route.children = filterChildren(route.children)
        }
        if (route.component) {
            // Layout ParentView 组件特殊处理
            if (route.component === 'Layout') {
                route.component = Layout
            } else if (route.component === 'ParentView') {
                route.component = ParentView
            } else if (route.component === 'InnerLink') {
                route.component = InnerLink
            } else {
                route.component = loadView(route.component)
            }
        }
        if (route.children != null && route.children && route.children.length) {
            route.children = filterAsyncRouter(route.children, route, type)
            if (!route.children.length) return false
        } else {
            delete route['children']
            delete route['redirect']
        }
        return true
    })
}

function filterChildren(childrenMap: any[], lastRouter: any = false) {
    var children: any[] = []
    childrenMap.forEach(el => {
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
export function filterDynamicRoutes(routes: any[]): any[] {
    const res: any[] = []
    routes.forEach(route => {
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

export const loadView = (view: string) => {
    return modules[`/src/views/${view}.vue`] ?? modules['/src/views/error/404.vue']
}

export default usePermissionStore
