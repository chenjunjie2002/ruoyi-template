import {hasPermission, hasRole} from '../utils/permission'

/** 当前账号的操作权限与角色标识。 */
export interface PermissionState {
    /**
     * 当前账号的操作权限标识
     *
     * @see [ALL_PERMISSIONS](../constants/auth.ts)
     */
    permissions: string[]
    /**
     * 当前账号的角色标识
     *
     * @see [ADMIN_ROLE](../constants/auth.ts)
     */
    roles: string[]
}

/** 按当前账号判断单项、任一项或全部权限与角色的函数集合。 */
export interface PermissionChecks {
    /**
     * 检查单项操作权限。
     *
     * @param permission - 目标权限标识
     * @returns 账号具有该权限或全部操作权限时为 true
     */
    hasPermi(permission: string): boolean
    /**
     * 检查是否匹配任一权限。
     *
     * @param permissions - 候选权限标识
     * @returns 至少匹配一项时为 true
     */
    hasPermiOr(permissions: string[]): boolean
    /**
     * 检查是否具备全部权限。
     *
     * @param permissions - 必需的权限标识
     * @returns 所有权限均匹配时为 true，空列表按当前端配置处理
     */
    hasPermiAnd(permissions: string[]): boolean
    /**
     * 检查单项角色。
     *
     * @param role - 目标角色标识
     * @returns 账号有对应角色或为管理员时为 true
     */
    hasRole(role: string): boolean
    /**
     * 检查是否拥有任一角色。
     *
     * @param roles - 候选角色标识
     * @returns 至少匹配一个角色时为 true
     */
    hasRoleOr(roles: string[]): boolean
    /**
     * 检查是否拥有全部角色。
     *
     * @param roles - 必需的角色标识
     * @returns 所有角色均匹配时为 true，空列表按当前端配置处理
     */
    hasRoleAnd(roles: string[]): boolean
}

// 延迟读取当前用户，避免在 Pinia 注册前创建会话或保留换号前的权限。
/**
 * 根据实时用户状态构造权限和角色判断方法。
 *
 * @param getUser - 读取当前用户权限和角色的函数
 * @param options - allowEmptyAnd 决定全部匹配时是否允许空列表
 * @returns 按单项、任一项和全部匹配的检查方法
 */
export function usePermission(getUser: () => PermissionState, {allowEmptyAnd}: {allowEmptyAnd: boolean}): PermissionChecks {
    function checkPermission(permission: string): boolean {
        return hasPermission(getUser().permissions, permission)
    }

    function checkRole(role: string): boolean {
        return hasRole(getUser().roles, role)
    }

    return {
        hasPermi: checkPermission,
        hasPermiOr: (permissions: string[]): boolean => permissions.some(checkPermission),
        hasPermiAnd: (permissions: string[]): boolean => (allowEmptyAnd || permissions.length > 0) && permissions.every(checkPermission),
        hasRole: checkRole,
        hasRoleOr: (roles: string[]): boolean => roles.some(checkRole),
        hasRoleAnd: (roles: string[]): boolean => (allowEmptyAnd || roles.length > 0) && roles.every(checkRole)
    }
}
