import useUserStore from '@/store/modules/user'
import {hasPermission, hasRole} from '@shared/utils/permission'

export function checkPermi(value: string[]): boolean {
    if (Array.isArray(value) && value.length > 0) return hasPermission(useUserStore().permissions, value)
    console.error(`need roles! Like checkPermi="['system:user:add','system:user:edit']"`)
    return false
}

export function checkRole(value: string[]): boolean {
    if (Array.isArray(value) && value.length > 0) return hasRole(useUserStore().roles, value)
    console.error(`need roles! Like checkRole="['admin','editor']"`)
    return false
}
