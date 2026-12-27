import {ADMIN_ROLE, ALL_PERMISSIONS} from '../constants/auth'

/**
 * 检查授权集合是否包含任一候选标识或通配标识。
 *
 * @param granted - 当前已授权标识
 * @param required - 单项或多个候选标识
 * @param wildcard - 与全部候选匹配的标识
 * @returns 候选非空且至少一项匹配时为 true
 */
function matches(granted: readonly string[], required: string | readonly string[], wildcard: string): boolean {
    if (!required?.length) return false
    if (typeof required === 'string') {
        return granted.includes(wildcard) || granted.includes(required)
    }
    return granted.some((item: string): boolean => item === wildcard || required.includes(item))
}

/**
 * 判断是否拥有任一目标操作权限。
 *
 * @param permissions - 已授权的操作权限
 * @param required - 目标权限标识或列表
 * @returns 命中权限标识或全部权限通配值时为 true，空条件返回 false
 */
export function hasPermission(permissions: readonly string[], required: string | readonly string[]): boolean {
    return matches(permissions, required, ALL_PERMISSIONS)
}

/**
 * 判断是否拥有任一目标角色。
 *
 * @param roles - 已授权的角色
 * @param required - 目标角色标识或列表
 * @returns 匹配角色或拥有管理员角色时为 true，空条件返回 false
 */
export function hasRole(roles: readonly string[], required: string | readonly string[]): boolean {
    return matches(roles, required, ADMIN_ROLE)
}
