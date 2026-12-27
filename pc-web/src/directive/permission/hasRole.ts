/**
 * v-hasRole 角色权限处理
 * Copyright (c) 2019 ruoyi
 */
import useUserStore from '@/store/modules/user'

export default {
    mounted(el: HTMLElement, binding: DirectiveBinding<string[]>): void {
        const {value}: typeof binding = binding
        const super_admin: string = "admin"
        const roles: string[] = useUserStore().roles

        if (value && value instanceof Array && value.length > 0) {
            const roleFlag: string[] = value

            const hasRole: boolean = roles.some((role: string): boolean => {
                return super_admin === role || roleFlag.includes(role)
            })

            if (!hasRole) {
                el.parentNode && el.parentNode.removeChild(el)
            }
        } else {
            throw new Error(`请设置角色权限标签值`)
        }
    }
}
