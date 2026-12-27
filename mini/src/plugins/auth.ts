import {useUserStore} from '@/store'

const ALL_PERMISSIONS: string = '*:*:*'
const ADMIN_ROLE: string = 'admin'

function hasPermi(permission: string): boolean {
    const {permissions}: ReturnType<typeof useUserStore> = useUserStore()
    return !!permission && (permissions.includes(ALL_PERMISSIONS) || permissions.includes(permission))
}

function hasRole(role: string): boolean {
    const {roles}: ReturnType<typeof useUserStore> = useUserStore()
    return !!role && (roles.includes(ADMIN_ROLE) || roles.includes(role))
}

export default {
    hasPermi,
    hasPermiOr: (permissions: string[]): boolean => permissions.some(hasPermi),
    hasPermiAnd: (permissions: string[]): boolean => permissions.length > 0 && permissions.every(hasPermi),
    hasRole,
    hasRoleOr: (roles: string[]): boolean => roles.some(hasRole),
    hasRoleAnd: (roles: string[]): boolean => roles.length > 0 && roles.every(hasRole)
}
