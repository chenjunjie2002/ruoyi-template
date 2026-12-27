import useUserStore from '@/store/modules/user'

/**
 * 字符权限校验
 * @param value 校验值
 * @returns {Boolean}
 */
export function checkPermi(value: string[]): boolean {
    if (value && value instanceof Array && value.length > 0) {
        const permissions: string[] = useUserStore().permissions
        const permissionDatas: string[] = value
        const all_permission: string = "*:*:*"

        const hasPermission: boolean = permissions.some((permission: string): boolean => {
            return all_permission === permission || permissionDatas.includes(permission)
        })

        if (!hasPermission) {
            return false
        }
        return true
    } else {
        console.error(`need roles! Like checkPermi="['system:user:add','system:user:edit']"`)
        return false
    }
}

/**
 * 角色权限校验
 * @param value 校验值
 * @returns {Boolean}
 */
export function checkRole(value: string[]): boolean {
    if (value && value instanceof Array && value.length > 0) {
        const roles: string[] = useUserStore().roles
        const permissionRoles: string[] = value
        const super_admin: string = "admin"

        const hasRole: boolean = roles.some((role: string): boolean => {
            return super_admin === role || permissionRoles.includes(role)
        })

        if (!hasRole) {
            return false
        }
        return true
    } else {
        console.error(`need roles! Like checkRole="['admin','editor']"`)
        return false
    }
}
