import {hasPermission, hasRole} from '../utils/permission'

export interface PermissionState {
    permissions: string[]
    roles: string[]
}

export interface PermissionChecks {
    hasPermi(permission: string): boolean
    hasPermiOr(permissions: string[]): boolean
    hasPermiAnd(permissions: string[]): boolean
    hasRole(role: string): boolean
    hasRoleOr(roles: string[]): boolean
    hasRoleAnd(roles: string[]): boolean
}

// 延迟读取当前用户，避免在 Pinia 注册前创建会话或保留换号前的权限。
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
