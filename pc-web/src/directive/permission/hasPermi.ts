/**
 * v-hasPermi 操作权限处理
 * Copyright (c) 2019 ruoyi
 */
import {checkPermi} from '@/utils/permission'

export default {
    /**
     * 检查操作权限并移除未授权的元素，未配置权限时抛出错误。
     *
     * @param el - 指令所在元素
     * @param options - 包含候选操作权限标识的指令绑定
     */
    mounted(el: HTMLElement, {value}: DirectiveBinding<string[]>): void {
        if (!Array.isArray(value) || value.length === 0) throw new Error(`请设置操作权限标签值`)
        if (!checkPermi(value)) el.parentNode?.removeChild(el)
    }
}
