/**
 * v-hasPermi 操作权限处理
 * Copyright (c) 2019 ruoyi
 */
import useUserStore from '@/store/modules/user'

export default {
    mounted(el: HTMLElement, binding: DirectiveBinding<string[]>): void {
        const {value}: typeof binding = binding
        const all_permission: string = "*:*:*"
        const permissions: string[] = useUserStore().permissions

        if (value && value instanceof Array && value.length > 0) {
            const permissionFlag: string[] = value

            const hasPermissions: boolean = permissions.some((permission: string): boolean => {
                return all_permission === permission || permissionFlag.includes(permission)
            })

            if (!hasPermissions) {
                el.parentNode && el.parentNode.removeChild(el)
            }
        } else {
            throw new Error(`请设置操作权限标签值`)
        }
    }
}
