import useUserStore from '@/store/modules/user'
import {hasPermission, hasRole} from '@shared/utils/permission'

/**
 * 判断当前 PC 账号是否匹配指定操作权限。
 *
 * @param value - 候选权限标识
 * @returns 具备任一权限或全部权限时为 true，空列表返回 false
 */
export function checkPermi(value: string[]): boolean {
    if (Array.isArray(value) && value.length > 0) return hasPermission(useUserStore().permissions, value)
    console.error(`need roles! Like checkPermi="['system:user:add','system:user:edit']"`)
    return false
}

/**
 * 判断当前 PC 账号是否匹配指定角色。
 *
 * @param value - 候选角色标识
 * @returns 拥有任一角色或为管理员时为 true，空列表返回 false
 */
export function checkRole(value: string[]): boolean {
    if (Array.isArray(value) && value.length > 0) return hasRole(useUserStore().roles, value)
    console.error(`need roles! Like checkRole="['admin','editor']"`)
    return false
}
