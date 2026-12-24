import request from '@/utils/request'
import type {
    R,
    AuthUserQueryParams,
    AuthUserSelectParams,
    RoleDeptTreeResult,
    RoleQueryParams,
    SysRole,
    SysUser,
    SysUserRole,
    TableDataInfo
} from '@/types'

// 查询角色列表
export function listRole(query: RoleQueryParams): Promise<TableDataInfo<SysRole>> {
    return request({
        url: '/system/role/list',
        method: 'get',
        params: query
    })
}

// 查询角色详细
export function getRole(roleId: string): Promise<R<SysRole>> {
    return request({
        url: '/system/role/' + roleId,
        method: 'get'
    })
}

// 新增角色
export function addRole(data: SysRole): Promise<R> {
    const {
        roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
        remark
    } = data
    return request({
        url: '/system/role',
        method: 'post',
        data: {
            roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status, menuIds,
            remark
        }
    })
}

// 修改角色
export function updateRole(data: SysRole): Promise<R> {
    const {
        roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status,
        menuIds, remark
    } = data
    return request({
        url: '/system/role',
        method: 'put',
        data: {
            roleId, roleName, roleKey, roleSort, dataScope, menuCheckStrictly, deptCheckStrictly, status,
            menuIds, remark
        }
    })
}

// 角色数据权限
export function dataScope(data: SysRole): Promise<R> {
    const {roleId, dataScope, deptCheckStrictly, deptIds} = data
    return request({
        url: '/system/role/dataScope',
        method: 'put',
        data: {roleId, dataScope, deptCheckStrictly, deptIds}
    })
}

// 角色状态修改
export function changeRoleStatus(roleId: string, status: string): Promise<R> {
    const data = {
        roleId,
        status
    }
    return request({
        url: '/system/role/changeStatus',
        method: 'put',
        data: data
    })
}

// 删除角色
export function delRole(roleId: string | string[]): Promise<R> {
    return request({
        url: '/system/role/' + roleId,
        method: 'delete'
    })
}

// 查询角色已授权用户列表
export function allocatedUserList(query: AuthUserQueryParams): Promise<TableDataInfo<SysUser>> {
    return request({
        url: '/system/role/authUser/allocatedList',
        method: 'get',
        params: query
    })
}

// 查询角色未授权用户列表
export function unallocatedUserList(query: AuthUserQueryParams): Promise<TableDataInfo<SysUser>> {
    return request({
        url: '/system/role/authUser/unallocatedList',
        method: 'get',
        params: query
    })
}

// 取消用户授权角色
export function authUserCancel(data: SysUserRole): Promise<R> {
    return request({
        url: '/system/role/authUser/cancel',
        method: 'put',
        data: data
    })
}

// 批量取消用户授权角色
export function authUserCancelAll(data: AuthUserSelectParams): Promise<R> {
    return request({
        url: '/system/role/authUser/cancelAll',
        method: 'put',
        params: data
    })
}

// 授权用户选择
export function authUserSelectAll(data: AuthUserSelectParams): Promise<R> {
    return request({
        url: '/system/role/authUser/selectAll',
        method: 'put',
        params: data
    })
}

// 根据角色ID查询部门树结构
export function deptTreeSelect(roleId: string): Promise<R<RoleDeptTreeResult>> {
    return request({
        url: '/system/role/deptTree/' + roleId,
        method: 'get'
    })
}
