import type {RouteComponent, RouteMeta} from 'vue-router'
import type {MetaVo} from '@shared/types/menu'
export type * from '@shared/types/menu'

/** 由后端菜单路由和本地配置生成的 PC 路由。 */
export interface AppRoute {
    /** 路由地址 */
    path: string
    /** 路由名称 */
    name?: string
    /** 页面组件或异步加载入口 */
    component?: RouteComponent | (() => Promise<{
        /** 异步加载模块默认导出的页面组件 */
        default: RouteComponent
    }>)
    /** 重定向地址，noRedirect 表示面包屑中不可点击 */
    redirect?: string
    /** 页面标题、图标与缓存等路由配置 */
    meta?: RouteMeta & MetaVo & {
        /** 是否固定在标签栏 */
        affix?: boolean,
        /** 当前路由对应的侧栏高亮路径 */
        activeMenu?: string
    }
    /** 子路由 */
    children?: AppRoute[]
    /** 是否隐藏侧栏中的该路由 */
    hidden?: boolean
    /** 只有一个子节点时是否仍展示父级菜单 */
    alwaysShow?: boolean
    /** 路由默认参数的 JSON 对象字符串 */
    query?: string
    /** 上级路由地址 */
    parentPath?: string
    /** 可访问该路由的角色标识 */
    roles?: string[]
    /** 该路由所需的操作权限 */
    permissions?: string[]
}
