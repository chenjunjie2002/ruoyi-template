import request from '@/utils/request'
import type {R, MenuQueryParams, MenuSortParams, RoleMenuTreeselectResult, SysMenu, TreeSelect} from '@/types'

// 查询菜单列表
export function listMenu(query?: MenuQueryParams): Promise<R<SysMenu[]>> {
    return request({
        url: '/system/menu/list',
        method: 'get',
        params: query
    })
}

// 查询菜单详细
export function getMenu(menuId: string): Promise<R<SysMenu>> {
    return request({
        url: '/system/menu/' + menuId,
        method: 'get'
    })
}

// 查询菜单下拉树结构
export function treeselect(): Promise<R<TreeSelect[]>> {
    return request({
        url: '/system/menu/treeselect',
        method: 'get'
    })
}

// 根据角色ID查询菜单下拉树结构
export function roleMenuTreeselect(roleId: string): Promise<R<RoleMenuTreeselectResult>> {
    return request({
        url: '/system/menu/roleMenuTreeselect/' + roleId,
        method: 'get'
    })
}

// 新增菜单
export function addMenu(data: SysMenu): Promise<R> {
    const {
        menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache, menuType,
        visible, status, perms, icon, remark
    } = data
    return request({
        url: '/system/menu',
        method: 'post',
        data: {
            menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache, menuType,
            visible, status, perms, icon, remark
        }
    })
}

// 修改菜单
export function updateMenu(data: SysMenu): Promise<R> {
    const {
        menuId, menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache,
        menuType, visible, status, perms, icon, remark
    } = data
    return request({
        url: '/system/menu',
        method: 'put',
        data: {
            menuId, menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache,
            menuType, visible, status, perms, icon, remark
        }
    })
}

// 保存菜单排序
export function updateMenuSort(data: MenuSortParams): Promise<R> {
    return request({
        url: '/system/menu/updateSort',
        method: 'put',
        data: data
    })
}

// 删除菜单
export function delMenu(menuId: string): Promise<R> {
    return request({
        url: '/system/menu/' + menuId,
        method: 'delete'
    })
}
