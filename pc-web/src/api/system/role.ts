import {post, query} from '@/utils/request'
import type {
    AuthUserQueryParams,
    AuthUserSelectParams,
    PageRes,
    R,
    RoleDeptTreeResult,
    RoleQueryParams,
    SysRole,
    SysUser,
    SysUserRole
} from '@/types'

// 查询角色列表
export function listRole(filters: RoleQueryParams): Promise<PageRes<SysRole>> {
    return query('/system/role/list', filters)
}

// 查询角色详细
export function getRole(roleId: string): Promise<R<SysRole>> {
    return query('/system/role/detail', {roleId})
}

// 新增角色
export function addRole(data: SysRole): Promise<R> {
    const {
        roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
        remark
    } = data
    return post('/system/role/add', {
        roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
        remark
    })
}

// 修改角色
export function updateRole(data: SysRole): Promise<R> {
    const {
        version, roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status,
        menuIds, remark
    } = data
    return post('/system/role/edit', {
        version, roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly,
        status, menuIds, remark
    })
}

// 角色数据权限
export function dataScope(data: SysRole): Promise<R> {
    const {version, roleId, dataScope, deptCheckStrictly, deptIds} = data
    return post('/system/role/dataScope', {version, roleId, dataScope, deptCheckStrictly, deptIds})
}

// 角色状态修改
export function changeRoleStatus(roleId: string, status: string, version: number): Promise<R> {
    const data = {
        roleId,
        status,
        version
    }
    return post('/system/role/changeStatus', data)
}

// 删除角色
export function delRole(roleId: string | string[]): Promise<R> {
    return post('/system/role/remove', {roleIds: Array.isArray(roleId) ? roleId : [roleId]})
}

// 查询角色已授权用户列表
export function allocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
    return query('/system/role/authUser/allocatedList', filters)
}

// 查询角色未授权用户列表
export function unallocatedUserList(filters: AuthUserQueryParams): Promise<PageRes<SysUser>> {
    return query('/system/role/authUser/unallocatedList', filters)
}

// 取消用户授权角色
export function authUserCancel(data: SysUserRole): Promise<R> {
    return post('/system/role/authUser/cancel', data)
}

// 批量取消用户授权角色
export function authUserCancelAll(data: AuthUserSelectParams): Promise<R> {
    return post('/system/role/authUser/cancelAll', data)
}

// 授权用户选择
export function authUserSelectAll(data: AuthUserSelectParams): Promise<R> {
    return post('/system/role/authUser/selectAll', data)
}

// 根据角色ID查询部门树结构
export function deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>> {
    return query('/system/role/deptTree', {roleId})
}
