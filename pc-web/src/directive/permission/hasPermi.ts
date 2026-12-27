/**
 * v-hasPermi 操作权限处理
 * Copyright (c) 2019 ruoyi
 */
import {checkPermi} from '@/utils/permission'

export default {
    mounted(el: HTMLElement, {value}: DirectiveBinding<string[]>): void {
        if (!Array.isArray(value) || value.length === 0) throw new Error(`请设置操作权限标签值`)
        if (!checkPermi(value)) el.parentNode?.removeChild(el)
    }
}
