import type {HttpClient} from '../client'
import type {AuthUserSelectParams, SysUserRole, RoleDeptTreeResult, AuthUserQueryParams, SysUser, R, PageRes, RoleQueryParams, SysRole} from '../../types'

/** 角色的跨端调用接口。 */
export interface RoleApi {
    /**
     * 分页查询角色。 `POST /system/role/list`
     * 在当前账号可见的范围内按角色名称、权限字符和状态等筛选。
     *
     * @param filters - 角色筛选条件和分页参数
     * @returns 角色列表及分页信息
     */
    listRole(filters: RoleQueryParams): Promise<PageRes<SysRole>>
    /**
     * 获取角色详情。 `POST /system/role/detail`
     * 读取可见角色的权限配置和版本，已选菜单通过角色菜单树获取。
     *
     * @param roleId - 角色编号
     * @returns 角色基本信息、数据范围和版本号
     */
    getRole(roleId: string): Promise<R<SysRole>>
    /**
     * 新增角色。 `POST /system/role/add`
     * 校验角色名称和权限字符的唯一性，并保存所选菜单。
     *
     * @param data - 角色资料和菜单编号列表
     * @returns 角色创建结果，data 为空
     */
    addRole(data: SysRole): Promise<R<void>>
    /**
     * 修改角色。 `POST /system/role/edit`
     * 按角色版本保存资料并替换菜单权限。
     *
     * @param data - 角色编号、版本号、角色资料和完整的菜单编号列表
     * @returns 角色修改结果，data 为空
     */
    updateRole(data: SysRole): Promise<R<void>>
    /**
     * 删除角色。 `POST /system/role/remove`
     * 校验数据范围，已分配给用户的角色需先解除授权。
     *
     * @param roleId - 单个角色编号或编号列表
     * @returns 角色删除结果，data 为空
     */
    delRole(roleId: string | string[]): Promise<R<void>>
    /**
     * 设置角色数据权限。 `POST /system/role/dataScope`
     * 更新数据范围和部门树联动设置，并替换已关联部门。
     *
     * @param data - 角色编号、版本号、数据范围及部门编号列表
     * @returns 数据权限保存结果，data 为空
     */
    dataScope(data: SysRole): Promise<R<void>>
    /**
     * 启用或停用角色。 `POST /system/role/changeStatus`
     * 按版本更新指定角色的状态。
     *
     * @param roleId - 角色编号
     * @param status - 目标状态，0 启用，1 停用
     * @param version - 列表或详情中的角色版本号
     * @returns 角色状态更新结果，data 为空
     */
    changeRoleStatus(roleId: string, status: string, version: number): Promise<R<void>>
    /**
     * 分页查询已授权用户。 `POST /system/role/authUser/allocatedList`
     * 查询当前数据范围内已经拥有指定角色的用户。
     *
     * @param filters - 角色编号、用户筛选条件和分页参数
     * @returns 已授权用户及分页信息
     */
    allocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>>
    /**
     * 分页查询待授权用户。 `POST /system/role/authUser/unallocatedList`
     * 查询当前数据范围内尚未拥有指定角色的用户。
     *
     * @param filters - 角色编号、用户筛选条件和分页参数
     * @returns 可选择的用户及分页信息
     */
    unallocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>>
    /**
     * 取消单个用户的角色授权。 `POST /system/role/authUser/cancel`
     * 解除指定用户与角色之间的关联，保留用户的其他角色。
     *
     * @param data - 角色编号和用户编号
     * @returns 取消授权结果，data 为空
     */
    authUserCancel(data: SysUserRole): Promise<R<void>>
    /**
     * 批量取消用户角色授权。 `POST /system/role/authUser/cancelAll`
     * 只解除提交的用户与指定角色之间的关联。
     *
     * @param data - 角色编号及待取消授权的用户编号列表
     * @returns 批量取消授权结果，data 为空
     */
    authUserCancelAll(data: AuthUserSelectParams): Promise<R<void>>
    /**
     * 批量授权用户。 `POST /system/role/authUser/selectAll`
     * 为选中的用户追加指定角色，保留已有的其他角色。
     *
     * @param data - 角色编号及待授权的用户编号列表
     * @returns 批量授权结果，data 为空
     */
    authUserSelectAll(data: AuthUserSelectParams): Promise<R<void>>
    /**
     * 查询角色数据权限部门树。 `POST /system/role/deptTree`
     * 按角色加载部门选项，并回显已选部门。
     *
     * @param roleId - 角色编号
     * @returns 部门树和已选部门编号
     */
    deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>>
}

/**
 * 将角色接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的角色接口
 */
export function createRoleApi(http: HttpClient): RoleApi {
    return {
        // 查询角色列表
        listRole(filters: RoleQueryParams): Promise<PageRes<SysRole>> {
            return http.query<PageRes<SysRole>>('/system/role/list', filters)
        },

        // 查询角色详细
        getRole(roleId: string): Promise<R<SysRole>> {
            return http.query<R<SysRole>>('/system/role/detail', {roleId})
        },

        // 新增角色
        addRole(data: SysRole): Promise<R<void>> {
            const {
                roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
                remark
            }: typeof data = data
            return http.post<R<void>>('/system/role/add', {
                roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
                remark
            })
        },

        // 修改角色
        updateRole(data: SysRole): Promise<R<void>> {
            const {
                version, roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status,
                menuIds, remark
            }: typeof data = data
            return http.post<R<void>>('/system/role/edit', {
                version, roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly,
                status, menuIds, remark
            })
        },

        // 删除角色
        delRole(roleId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/role/remove', {roleIds: Array.isArray(roleId) ? roleId : [roleId]})
        },

        dataScope(data: SysRole): Promise<R<void>> {
            const {version, roleId, dataScope, deptCheckStrictly, deptIds}: typeof data = data
            return http.post<R<void>>('/system/role/dataScope', {version, roleId, dataScope, deptCheckStrictly, deptIds})
        },

        changeRoleStatus(roleId: string, status: string, version: number): Promise<R<void>> {
            const data: { roleId: string; status: string; version: number } = {
                roleId,
                status,
                version
            }
            return http.post<R<void>>('/system/role/changeStatus', data)
        },

        allocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
            return http.query<PageRes<SysUser>>('/system/role/authUser/allocatedList', filters)
        },

        unallocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
            return http.query<PageRes<SysUser>>('/system/role/authUser/unallocatedList', filters)
        },

        authUserCancel(data: SysUserRole): Promise<R<void>> {
            return http.post<R<void>>('/system/role/authUser/cancel', data)
        },

        authUserCancelAll(data: AuthUserSelectParams): Promise<R<void>> {
            return http.post<R<void>>('/system/role/authUser/cancelAll', data)
        },

        authUserSelectAll(data: AuthUserSelectParams): Promise<R<void>> {
            return http.post<R<void>>('/system/role/authUser/selectAll', data)
        },

        deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>> {
            return http.query<R<RoleDeptTreeResult>>('/system/role/deptTree', {roleId})
        }
    }
}
