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

// 角色数据权限
export function dataScope(data: SysRole): Promise<R<void>> {
    const {version, roleId, dataScope, deptCheckStrictly, deptIds}: typeof data = data
    return post<R<void>>('/system/role/dataScope', {version, roleId, dataScope, deptCheckStrictly, deptIds})
}

// 角色状态修改
export function changeRoleStatus(roleId: string, status: string, version: number): Promise<R<void>> {
    const data: { roleId: string; status: string; version: number } = {
        roleId,
        status,
        version
    }
    return post<R<void>>('/system/role/changeStatus', data)
}

// 查询角色已授权用户列表
export function allocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
    return query<PageRes<SysUser>>('/system/role/authUser/allocatedList', filters)
}

// 查询角色未授权用户列表
export function unallocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
    return query<PageRes<SysUser>>('/system/role/authUser/unallocatedList', filters)
}

// 取消用户授权角色
export function authUserCancel(data: SysUserRole): Promise<R<void>> {
    return post<R<void>>('/system/role/authUser/cancel', data)
}

// 批量取消用户授权角色
export function authUserCancelAll(data: AuthUserSelectParams): Promise<R<void>> {
    return post<R<void>>('/system/role/authUser/cancelAll', data)
}

// 授权用户选择
export function authUserSelectAll(data: AuthUserSelectParams): Promise<R<void>> {
    return post<R<void>>('/system/role/authUser/selectAll', data)
}

// 根据角色ID查询部门树结构
export function deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>> {
    return query<R<RoleDeptTreeResult>>('/system/role/deptTree', {roleId})
}
