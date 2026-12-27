import type {HttpClient} from '../client'
import type {R, TreeSelect, MenuQueryParams, SysMenu, Menu, RoleMenuTreeselectResult} from '../../types'

export interface MenuApi {
    listMenu(filters?: MenuQueryParams): Promise<R<Menu[]>>
    getMenu(menuId: string): Promise<R<Menu>>
    treeselect(): Promise<R<TreeSelect[]>>
    roleMenuTreeselect(roleId: string): Promise<R<RoleMenuTreeselectResult>>
    addMenu(data: SysMenu): Promise<R<void>>
    updateMenu(data: SysMenu): Promise<R<void>>
    delMenu(menuId: string): Promise<R<void>>
}

export function createMenuApi(http: HttpClient): MenuApi {
    return {
        // 查询菜单列表
        listMenu(filters?: MenuQueryParams): Promise<R<Menu[]>> {
            return http.query<R<Menu[]>>('/system/menu/list', filters)
        },

        // 查询菜单详细
        getMenu(menuId: string): Promise<R<Menu>> {
            return http.query<R<Menu>>('/system/menu/detail', {menuId})
        },

        // 查询菜单下拉树结构
        treeselect(): Promise<R<TreeSelect[]>> {
            return http.query<R<TreeSelect[]>>('/system/menu/treeselect')
        },

        // 根据角色ID查询菜单下拉树结构
        roleMenuTreeselect(roleId: string): Promise<R<RoleMenuTreeselectResult>> {
            return http.query<R<RoleMenuTreeselectResult>>('/system/menu/roleMenuTreeselect', {roleId})
        },

        // 新增菜单
        addMenu(data: SysMenu): Promise<R<void>> {
            const {
                menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache, menuType,
                visible, status, perms, icon, remark
            }: typeof data = data
            return http.post<R<void>>('/system/menu/add', {
                menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache, menuType,
                visible, status, perms, icon, remark
            })
        },

        // 修改菜单
        updateMenu(data: SysMenu): Promise<R<void>> {
            const {
                version, menuId, menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache,
                menuType, visible, status, perms, icon, remark
            }: typeof data = data
            return http.post<R<void>>('/system/menu/edit', {
                version, menuId, menuName, parentId, orderNum, path, component, query, routeName, isFrame, isCache,
                menuType, visible, status, perms, icon, remark
            })
        },

        // 删除菜单
        delMenu(menuId: string): Promise<R<void>> {
            return http.post<R<void>>('/system/menu/remove', {menuId})
        }
    }
}
