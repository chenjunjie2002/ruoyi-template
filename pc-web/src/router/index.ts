import type {
    RouteRecordRaw,
    RouteLocationNormalizedGeneric,
    Router,
    RouteLocationNormalizedLoadedGeneric,
    RouteComponent
} from 'vue-router'
import type {AppRoute} from '@/types'
import {createRouter, createWebHistory} from 'vue-router'
/* Layout */
import Layout from '@/layout/index.vue'

/** 无需动态加载菜单即可注册的基础路由。 */
export const constantRoutes: AppRoute[] = [
    {
        path: '/redirect',
        component: Layout,
        hidden: true,
        children: [
            {
                path: '/redirect/:path(.*)',
                /**
                 * 按需加载路由重定向页面。
                 *
                 * @returns 对应的 Vue 页面模块
                 */
                component: (): Promise<{default: RouteComponent}> => import('@/views/redirect/index.vue')
            }
        ]
    },
    {
        path: '/login',
        /**
         * 按需加载登录页面。
         *
         * @returns 对应的 Vue 页面模块
         */
        component: (): Promise<{default: RouteComponent}> => import('@/views/login.vue'),
        hidden: true
    },
    {
        path: '/register',
        /**
         * 按需加载用户注册页面。
         *
         * @returns 对应的 Vue 页面模块
         */
        component: (): Promise<{default: RouteComponent}> => import('@/views/register.vue'),
        hidden: true
    },
    {
        path: "/:pathMatch(.*)*",
        /**
         * 按需加载页面不存在提示页面。
         *
         * @returns 对应的 Vue 页面模块
         */
        component: (): Promise<{default: RouteComponent}> => import('@/views/error/404.vue'),
        hidden: true
    },
    {
        path: '/401',
        /**
         * 按需加载无权限提示页面。
         *
         * @returns 对应的 Vue 页面模块
         */
        component: (): Promise<{default: RouteComponent}> => import('@/views/error/401.vue'),
        hidden: true
    },
    {
        path: '',
        component: Layout,
        redirect: '/index',
        children: [
            {
                path: '/index',
                /**
                 * 按需加载首页页面。
                 *
                 * @returns 对应的 Vue 页面模块
                 */
                component: (): Promise<{default: RouteComponent}> => import('@/views/index.vue'),
                name: 'Index',
                meta: {title: '首页', icon: 'dashboard', affix: true}
            }
        ]
    },
    {
        path: '/lock',
        /**
         * 按需加载锁屏页面。
         *
         * @returns 对应的 Vue 页面模块
         */
        component: (): Promise<{default: RouteComponent}> => import('@/views/lock.vue'),
        hidden: true,
        meta: {title: '锁定屏幕'}
    },
    {
        path: '/user',
        component: Layout,
        hidden: true,
        redirect: 'noredirect',
        children: [
            {
                path: 'profile/:activeTab?',
                /**
                 * 按需加载个人中心页面。
                 *
                 * @returns 对应的 Vue 页面模块
                 */
                component: (): Promise<{default: RouteComponent}> => import('@/views/system/user/profile/index.vue'),
                name: 'Profile',
                meta: {title: '个人中心', icon: 'user'}
            }
        ]
    }
]

// 字典数据沿用字典管理的查询权限和菜单，保留独立的记录历史入口。
/** 支持从管理页进入变更历史的业务模块。 */
const changePages: { resource: string; key: string; title: string }[] = [
    {key: 'user', title: '用户变更日志'},
    {key: 'role', title: '角色变更日志'},
    {key: 'menu', title: '菜单变更日志'},
    {key: 'dept', title: '部门变更日志'},
    {key: 'post', title: '岗位变更日志'},
    {key: 'dict', title: '字典变更日志'},
    {key: 'data', title: '字典数据变更日志'},
    {key: 'config', title: '参数变更日志'},
    {key: 'notice', title: '公告变更日志'}
].map((page: { key: string; title: string }): { resource: string; key: string; title: string } => ({...page, resource: page.key === 'data' ? 'dict' : page.key}))

/** 可进入变更日志页面的业务查询权限集合。 */
export const changePermissions: string[] = [...new Set<string>(changePages.map((page: { resource: string; key: string; title: string }): string => 'system:' + page.resource + ':query'))]

/** 按用户权限追加的业务详情与授权路由。 */
export const dynamicRoutes: AppRoute[] = [
    ...changePages.map(({key, title, resource}: { resource: string; key: string; title: string }): AppRoute => ({
        path: '/system/' + key + '-changes',
        component: Layout,
        hidden: true,
        permissions: ['system:' + resource + ':query'],
        children: [
            {
                path: 'index/:objectId(\\d+)?',
                component: (): Promise<{default: RouteComponent}> => import('@/views/monitor/operlog/changes.vue'),
                name: key.charAt(0).toUpperCase() + key.slice(1) + 'Changes',
                meta: {title, activeMenu: '/system/' + resource, changeSource: key, noCache: true}
            }
        ]
    })),
    {
        path: '/system/user-auth',
        component: Layout,
        hidden: true,
        permissions: ['system:user:edit'],
        children: [
            {
                path: 'role/:userId(\\d+)',
                /**
                 * 按需加载用户角色分配页面。
                 *
                 * @returns 对应的 Vue 页面模块
                 */
                component: (): Promise<{default: RouteComponent}> => import('@/views/system/user/authRole.vue'),
                name: 'AuthRole',
                meta: {title: '分配角色', activeMenu: '/system/user'}
            }
        ]
    },
    {
        path: '/system/role-auth',
        component: Layout,
        hidden: true,
        permissions: ['system:role:edit'],
        children: [
            {
                path: 'user/:roleId(\\d+)',
                /**
                 * 按需加载角色用户分配页面。
                 *
                 * @returns 对应的 Vue 页面模块
                 */
                component: (): Promise<{default: RouteComponent}> => import('@/views/system/role/authUser.vue'),
                name: 'AuthUser',
                meta: {title: '分配用户', activeMenu: '/system/role'}
            }
        ]
    },
    {
        path: '/system/dict-data',
        component: Layout,
        hidden: true,
        permissions: ['system:dict:list'],
        children: [
            {
                path: 'index/:dictId(\\d+)',
                /**
                 * 按需加载字典数据管理页面。
                 *
                 * @returns 对应的 Vue 页面模块
                 */
                component: (): Promise<{default: RouteComponent}> => import('@/views/system/dict/data.vue'),
                name: 'Data',
                meta: {title: '字典数据', activeMenu: '/system/dict'}
            }
        ]
    }
]

/** PC 端路由实例，基础路由在初始化时注册。 */
const router: Router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: constantRoutes as RouteRecordRaw[],
    /**
     * 返回历史记录中的滚动位置，新页面默认从顶部显示。
     *
     * @param _to - 目标路由
     * @param _from - 前一条路由
     * @param savedPosition - 历史记录中保存的坐标，无记录时为 null
     * @returns 本次导航使用的滚动坐标
     */
    scrollBehavior(_to: RouteLocationNormalizedGeneric, _from: RouteLocationNormalizedLoadedGeneric, savedPosition: {left: number, top: number} | null): {left: number, top: number} | { top: number } {
        if (savedPosition) {
            return savedPosition
        }
        return {top: 0}
    },
})

export default router
