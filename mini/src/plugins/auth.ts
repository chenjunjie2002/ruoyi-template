import {useUserStore} from '@/store'

const ALL_PERMISSIONS = '*:*:*'
const ADMIN_ROLE = 'admin'

function hasPermi(permission: string) {
    const {permissions} = useUserStore()
    return !!permission && (permissions.includes(ALL_PERMISSIONS) || permissions.includes(permission))
}

function hasRole(role: string) {
    const {roles} = useUserStore()
    return !!role && (roles.includes(ADMIN_ROLE) || roles.includes(role))
}

export default {
    hasPermi,
    hasPermiOr: (permissions: string[]) => permissions.some(hasPermi),
    hasPermiAnd: (permissions: string[]) => permissions.length > 0 && permissions.every(hasPermi),
    hasRole,
    hasRoleOr: (roles: string[]) => roles.some(hasRole),
    hasRoleAnd: (roles: string[]) => roles.length > 0 && roles.every(hasRole)
}
