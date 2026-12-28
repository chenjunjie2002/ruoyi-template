import type {HttpClient} from '../client'
import type {MenuSortParams, R, TreeSelect, MenuQueryParams, SysMenu, Menu, RoleMenuTreeselectResult} from '../../types'

/** 菜单和授权树的跨端调用接口。 */
export interface MenuApi {
    /**
     * 查询菜单列表。 `POST /system/menu/list`
     * 按当前用户权限筛选，客户端可按 parentId 组装树。
     *
     * @param filters - 可选的菜单筛选条件
     * @returns 未分页的菜单列表
     */
    listMenu(filters?: MenuQueryParams): Promise<R<Menu[]>>
    /**
     * 获取菜单详情。 `POST /system/menu/detail`
     * 读取单个目录、菜单或按钮的配置。
     *
     * @param menuId - 菜单编号
     * @returns 菜单的路由、权限、显示配置及版本号
     */
    getMenu(menuId: string): Promise<R<Menu>>
    /**
     * 查询菜单选择树。 `POST /system/menu/treeselect`
     * 按当前账号可见的菜单构建树形选项。
     *
     * @returns 带禁用标记的菜单树
     */
    treeselect(): Promise<R<TreeSelect[]>>
    /**
     * 查询角色菜单授权树。 `POST /system/menu/roleMenuTreeselect`
     * 在可见菜单树中回显指定角色已选的菜单。
     *
     * @param roleId - 待配置的角色编号
     * @returns 菜单树及已选菜单编号
     */
    roleMenuTreeselect(roleId: string): Promise<R<RoleMenuTreeselectResult>>
    /**
     * 新增菜单。 `POST /system/menu/add`
     * 按节点类型校验路由与权限，外链地址须以 http:// 或 https:// 开头。
     *
     * @param data - 上级编号、节点类型、路由及权限配置
     * @returns 菜单创建结果，data 为空
     */
    addMenu(data: SysMenu): Promise<R<void>>
    /**
     * 修改菜单。 `POST /system/menu/edit`
     * 按版本更新节点，不能把自己或自己的下级设为上级。
     *
     * @param data - 菜单编号、版本号和节点配置
     * @returns 菜单修改结果，data 为空
     */
    updateMenu(data: SysMenu): Promise<R<void>>
    /**
     * 删除菜单。 `POST /system/menu/remove`
     * 存在子节点或已分配给角色的菜单无法删除。
     *
     * @param menuId - 待删除的菜单编号
     * @returns 菜单删除结果，data 为空
     */
    delMenu(menuId: string): Promise<R<void>>
    /**
     * 批量调整菜单顺序。 `POST /system/menu/updateSort`
     * 菜单编号、顺序和版本按数组下标对应，任一记录冲突时整批回滚。
     *
     * @param data - 等长的菜单编号、显示顺序和版本号数组
     * @returns 排序保存结果，data 为空
     */
    updateMenuSort(data: MenuSortParams): Promise<R<void>>
}

/**
 * 将菜单和授权树接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的菜单和授权树接口
 */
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
        },

        updateMenuSort(data: MenuSortParams): Promise<R<void>> {
            return http.post<R<void>>('/system/menu/updateSort', data)
        }
    }
}
