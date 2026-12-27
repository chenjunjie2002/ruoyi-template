import {post, query} from '@/utils/request'
import type {R, MenuQueryParams, MenuSortParams, RoleMenuTreeselectResult, SysMenu, TreeSelect} from '@/types'

// 查询菜单列表
export function listMenu(filters?: MenuQueryParams): Promise<R<SysMenu[]>> {
    return query<R<SysMenu[]>>('/system/menu/list', filters)
}

// 查询菜单详细
export function getMenu(menuId: string): Promise<R<SysMenu>> {
    return query<R<SysMenu>>('/system/menu/detail', {menuId})
}

// 查询菜单下拉树结构
export function treeselect(): Promise<R<TreeSelect[]>> {
    return query<R<TreeSelect[]>>('/system/menu/treeselect')
}

// 根据角色ID查询菜单下拉树结构
export function roleMenuTreeselect(roleId: string): Promise<R<RoleMenuTreeselectResult>> {
    return query<R<RoleMenuTreeselectResult>>('/system/menu/roleMenuTreeselect', {roleId})
}

// 新增菜单
export function addMenu(data: SysMenu): Promise<R> {
    const {
        menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache, menuType,
        visible, status, perms, icon, remark
    }: typeof data = data
    return post<R>('/system/menu/add', {
        menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache, menuType,
        visible, status, perms, icon, remark
    })
}

// 修改菜单
export function updateMenu(data: SysMenu): Promise<R> {
    const {
        version, menuId, menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache,
        menuType, visible, status, perms, icon, remark
    }: typeof data = data
    return post<R>('/system/menu/edit', {
        version, menuId, menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache,
        menuType, visible, status, perms, icon, remark
    })
}

// 保存菜单排序
export function updateMenuSort(data: MenuSortParams): Promise<R> {
    return post<R>('/system/menu/updateSort', data)
}

// 删除菜单
export function delMenu(menuId: string): Promise<R> {
    return post<R>('/system/menu/remove', {menuId})
}
