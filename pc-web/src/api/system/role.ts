import {createRoleApi, type RoleApi} from '@shared/api/system/role'
import {apiClient, query, post} from '@/utils/request'
import type {
    R,
    PageRes,
    AuthUserSelectParams,
    SysUserRole,
    SysRole,
    RoleDeptTreeResult,
    AuthUserQueryParams,
    SysUser
} from '@/types'

export const {listRole, getRole, addRole, updateRole, delRole}: RoleApi = createRoleApi(apiClient())

/**
 * 设置角色数据权限。 `POST /system/role/dataScope`
 * 更新数据范围和部门树联动设置，并替换已关联部门。
 *
 * @param data - 角色编号、版本号、数据范围及部门编号列表
 * @returns 数据权限保存结果，data 为空
 */
export function dataScope(data: SysRole): Promise<R<void>> {
    const {version, roleId, dataScope, deptCheckStrictly, deptIds}: typeof data = data
    return post<R<void>>('/system/role/dataScope', {version, roleId, dataScope, deptCheckStrictly, deptIds})
}

/**
 * 启用或停用角色。 `POST /system/role/changeStatus`
 * 按版本更新指定角色的状态。
 *
 * @param roleId - 角色编号
 * @param status - 目标状态，0 启用，1 停用
 * @param version - 列表或详情中的角色版本号
 * @returns 角色状态更新结果，data 为空
 */
export function changeRoleStatus(roleId: string, status: string, version: number): Promise<R<void>> {
    const data: { roleId: string; status: string; version: number } = {
        roleId,
        status,
        version
    }
    return post<R<void>>('/system/role/changeStatus', data)
}

/**
 * 分页查询已授权用户。 `POST /system/role/authUser/allocatedList`
 * 查询当前数据范围内已经拥有指定角色的用户。
 *
 * @param filters - 角色编号、用户筛选条件和分页参数
 * @returns 已授权用户及分页信息
 */
export function allocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
    return query<PageRes<SysUser>>('/system/role/authUser/allocatedList', filters)
}

/**
 * 分页查询待授权用户。 `POST /system/role/authUser/unallocatedList`
 * 查询当前数据范围内尚未拥有指定角色的用户。
 *
 * @param filters - 角色编号、用户筛选条件和分页参数
 * @returns 可选择的用户及分页信息
 */
export function unallocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
    return query<PageRes<SysUser>>('/system/role/authUser/unallocatedList', filters)
}

/**
 * 取消单个用户的角色授权。 `POST /system/role/authUser/cancel`
 * 解除指定用户与角色之间的关联，保留用户的其他角色。
 *
 * @param data - 角色编号和用户编号
 * @returns 取消授权结果，data 为空
 */
export function authUserCancel(data: SysUserRole): Promise<R<void>> {
    return post<R<void>>('/system/role/authUser/cancel', data)
}

/**
 * 批量取消用户角色授权。 `POST /system/role/authUser/cancelAll`
 * 只解除提交的用户与指定角色之间的关联。
 *
 * @param data - 角色编号及待取消授权的用户编号列表
 * @returns 批量取消授权结果，data 为空
 */
export function authUserCancelAll(data: AuthUserSelectParams): Promise<R<void>> {
    return post<R<void>>('/system/role/authUser/cancelAll', data)
}

/**
 * 批量授权用户。 `POST /system/role/authUser/selectAll`
 * 为选中的用户追加指定角色，保留已有的其他角色。
 *
 * @param data - 角色编号及待授权的用户编号列表
 * @returns 批量授权结果，data 为空
 */
export function authUserSelectAll(data: AuthUserSelectParams): Promise<R<void>> {
    return post<R<void>>('/system/role/authUser/selectAll', data)
}

/**
 * 查询角色数据权限部门树。 `POST /system/role/deptTree`
 * 按角色加载部门选项，并回显已选部门。
 *
 * @param roleId - 角色编号
 * @returns 部门树和已选部门编号
 */
export function deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>> {
    return query<R<RoleDeptTreeResult>>('/system/role/deptTree', {roleId})
}
