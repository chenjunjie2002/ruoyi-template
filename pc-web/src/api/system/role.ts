import {post, query} from '@/utils/request'
import type {
    R,
    AuthUserQueryParams,
    AuthUserSelectParams,
    RoleDeptTreeResult,
    RoleQueryParams,
    SysRole,
    SysUser,
    SysUserRole,
    PageRes
} from '@/types'

// 查询角色列表
export function listRole(filters: RoleQueryParams): Promise<PageRes<SysRole>> {
    return query<PageRes<SysRole>>('/system/role/list', filters)
}

// 查询角色详细
export function getRole(roleId: string): Promise<R<SysRole>> {
    return query<R<SysRole>>('/system/role/detail', {roleId})
}

// 新增角色
export function addRole(data: SysRole): Promise<R> {
    const {
        roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
        remark
    }: typeof data = data
    return post<R>('/system/role/add', {
        roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
        remark
    })
}

// 修改角色
export function updateRole(data: SysRole): Promise<R> {
    const {
        version, roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status,
        menuIds, remark
    }: typeof data = data
    return post<R>('/system/role/edit', {
        version, roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly,
        status, menuIds, remark
    })
}

// 角色数据权限
export function dataScope(data: SysRole): Promise<R> {
    const {version, roleId, dataScope, deptCheckStrictly, deptIds}: typeof data = data
    return post<R>('/system/role/dataScope', {version, roleId, dataScope, deptCheckStrictly, deptIds})
}

// 角色状态修改
export function changeRoleStatus(roleId: string, status: string, version: number): Promise<R> {
    const data: { roleId: string; status: string; version: number } = {
        roleId,
        status,
        version
    }
    return post<R>('/system/role/changeStatus', data)
}

// 删除角色
export function delRole(roleId: string | string[]): Promise<R> {
    return post<R>('/system/role/remove', {roleIds: Array.isArray(roleId) ? roleId : [roleId]})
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
export function authUserCancel(data: SysUserRole): Promise<R> {
    return post<R>('/system/role/authUser/cancel', data)
}

// 批量取消用户授权角色
export function authUserCancelAll(data: AuthUserSelectParams): Promise<R> {
    return post<R>('/system/role/authUser/cancelAll', data)
}

// 授权用户选择
export function authUserSelectAll(data: AuthUserSelectParams): Promise<R> {
    return post<R>('/system/role/authUser/selectAll', data)
}

// 根据角色ID查询部门树结构
export function deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>> {
    return query<R<RoleDeptTreeResult>>('/system/role/deptTree', {roleId})
}
