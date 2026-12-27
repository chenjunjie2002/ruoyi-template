import type {HttpClient} from '../client'
import type {R, PageRes, RoleQueryParams, SysRole} from '../../types'

export interface RoleApi {
    listRole(filters: RoleQueryParams): Promise<PageRes<SysRole>>
    getRole(roleId: string): Promise<R<SysRole>>
    addRole(data: SysRole): Promise<R<void>>
    updateRole(data: SysRole): Promise<R<void>>
    delRole(roleId: string | string[]): Promise<R<void>>
}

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
        }
    }
}
