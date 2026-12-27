/**
 * v-hasRole 角色权限处理
 * Copyright (c) 2019 ruoyi
 */
import {checkRole} from '@/utils/permission'

export default {
    /**
     * 检查角色并移除未授权的元素，未配置角色时抛出错误。
     *
     * @param el - 指令所在元素
     * @param options - 包含候选角色标识的指令绑定
     */
    mounted(el: HTMLElement, {value}: DirectiveBinding<string[]>): void {
        if (!Array.isArray(value) || value.length === 0) throw new Error(`请设置角色权限标签值`)
        if (!checkRole(value)) el.parentNode?.removeChild(el)
    }
}
