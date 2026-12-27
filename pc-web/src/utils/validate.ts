import {maxSortOrder} from '@shared/ui-fields'

// 表单和行内排序共用同一整数约束，不由数字框自动截断或四舍五入。
export const sortOrderRule: { required: boolean; type: 'integer'; min: number; max: 2147483647; message: string; trigger: string } = {
    required: true, type: 'integer' as const, min: 0, max: maxSortOrder,
    message: '排序必须为 0 到 ' + maxSortOrder + ' 的整数', trigger: 'blur'
}

export function validSortOrder(value?: number): boolean {
    return value != null && Number.isInteger(value) && value >= sortOrderRule.min && value <= sortOrderRule.max
}

export * from '@shared/utils/validate'
