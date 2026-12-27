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

/**
 * Note: 路由配置项
 *
 * hidden: true                     // 当设置 true 的时候该路由不会再侧边栏出现 如401，login等页面，或者如一些编辑页面/edit/1
 * alwaysShow: true                 // 当你一个路由下面的 children 声明的路由大于1个时，自动会变成嵌套的模式--如组件页面
 *                                  // 只有一个时，会将那个子路由当做根路由显示在侧边栏--如引导页面
 *                                  // 若你想不管路由下面的 children 声明的个数都显示你的根路由
 *                                  // 你可以设置 alwaysShow: true，这样它就会忽略之前定义的规则，一直显示根路由
 * redirect: noRedirect             // 当设置 noRedirect 的时候该路由在面包屑导航中不可被点击
 * name:'router-name'               // 设定路由的名字，一定要填写不然使用<keep-alive>时会出现各种问题
 * query: '{"id": 1, "name": 'ry'}' // 访问路由的默认传递参数
 * roles: ['admin', 'common']       // 访问路由的角色权限
 * permissions: ['a:a:a', 'b:b:b']  // 访问路由的菜单权限
 * meta : {
 noCache: true                   // 如果设置为true，则不会被 <keep-alive> 缓存(默认 false)
 title: 'title'                  // 设置该路由在侧边栏和面包屑中展示的名字
 icon: 'svg-name'                // 设置该路由的图标，对应路径src/assets/icons/svg
 breadcrumb: false               // 如果设置为false，则不会在breadcrumb面包屑中显示
 activeMenu: '/system/user'      // 当路由设置了该属性，则会高亮相对应的侧边栏。
 }
 */

// 公共路由
export const constantRoutes: AppRoute[] = [
    {
        path: '/redirect',
        component: Layout,
        hidden: true,
        children: [
            {
                path: '/redirect/:path(.*)',
                component: (): Promise<{default: RouteComponent}> => import('@/views/redirect/index.vue')
            }
        ]
    },
    {
        path: '/login',
        component: (): Promise<{default: RouteComponent}> => import('@/views/login.vue'),
        hidden: true
    },
    {
        path: '/register',
        component: (): Promise<{default: RouteComponent}> => import('@/views/register.vue'),
        hidden: true
    },
    {
        path: "/:pathMatch(.*)*",
        component: (): Promise<{default: RouteComponent}> => import('@/views/error/404.vue'),
        hidden: true
    },
    {
        path: '/401',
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
                component: (): Promise<{default: RouteComponent}> => import('@/views/index.vue'),
                name: 'Index',
                meta: {title: '首页', icon: 'dashboard', affix: true}
            }
        ]
    },
    {
        path: '/lock',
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
                component: (): Promise<{default: RouteComponent}> => import('@/views/system/user/profile/index.vue'),
                name: 'Profile',
                meta: {title: '个人中心', icon: 'user'}
            }
        ]
    }
]

// 字典数据沿用字典管理的查询权限和菜单，保留独立的记录历史入口。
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

export const changePermissions: string[] = [...new Set<string>(changePages.map((page: { resource: string; key: string; title: string }): string => 'system:' + page.resource + ':query'))]

// 动态路由，基于用户权限动态去加载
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
                component: (): Promise<{default: RouteComponent}> => import('@/views/system/dict/data.vue'),
                name: 'Data',
                meta: {title: '字典数据', activeMenu: '/system/dict'}
            }
        ]
    }
]

const router: Router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: constantRoutes as RouteRecordRaw[],
    scrollBehavior(_to: RouteLocationNormalizedGeneric, _from: RouteLocationNormalizedLoadedGeneric, savedPosition: {left: number, top: number} | null): {left: number, top: number} | { top: number } {
        if (savedPosition) {
            return savedPosition
        }
        return {top: 0}
    },
})

export default router
