import type {HttpClient} from '../client'
import type {R, PageRes, RoleQueryParams, SysRole} from '../../types'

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
        }
    }
}
