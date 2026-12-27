import {ADMIN_ROLE, ALL_PERMISSIONS} from '../constants/auth'

function matches(granted: readonly string[], required: string | readonly string[], wildcard: string): boolean {
    if (!required?.length) return false
    if (typeof required === 'string') {
        return granted.includes(wildcard) || granted.includes(required)
    }
    return granted.some((item: string): boolean => item === wildcard || required.includes(item))
}

export function hasPermission(permissions: readonly string[], required: string | readonly string[]): boolean {
    return matches(permissions, required, ALL_PERMISSIONS)
}

export function hasRole(roles: readonly string[], required: string | readonly string[]): boolean {
    return matches(roles, required, ADMIN_ROLE)
}
