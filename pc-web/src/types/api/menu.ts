import type {RouteComponent, RouteMeta} from 'vue-router'
import type {MetaVo} from '@shared/types/menu'
export type * from '@shared/types/menu'

/** 页面菜单已将服务端组件路径解析为 Vue 组件。 */
export interface AppRoute {
    path: string
    name?: string
    component?: RouteComponent | (() => Promise<{default: RouteComponent}>)
    redirect?: string
    meta?: RouteMeta & MetaVo & {affix?: boolean, activeMenu?: string}
    children?: AppRoute[]
    hidden?: boolean
    alwaysShow?: boolean
    query?: string
    parentPath?: string
    roles?: string[]
    permissions?: string[]
}
