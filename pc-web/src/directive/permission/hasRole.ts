/**
 * v-hasRole 角色权限处理
 * Copyright (c) 2019 ruoyi
 */
import {checkRole} from '@/utils/permission'

export default {
    mounted(el: HTMLElement, {value}: DirectiveBinding<string[]>): void {
        if (!Array.isArray(value) || value.length === 0) throw new Error(`请设置角色权限标签值`)
        if (!checkRole(value)) el.parentNode?.removeChild(el)
    }
}
