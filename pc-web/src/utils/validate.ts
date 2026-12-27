import {maxSortOrder} from '@shared/ui-fields'

// 表单和行内排序共用同一整数约束，不由数字框自动截断或四舍五入。
/** 表单排序字段的非负整数校验规则。 */
export const sortOrderRule: { required: boolean; type: 'integer'; min: number; max: 2147483647; message: string; trigger: string } = {
    required: true, type: 'integer' as const, min: 0, max: maxSortOrder,
    message: '排序必须为 0 到 ' + maxSortOrder + ' 的整数', trigger: 'blur'
}

/**
 * 校验排序值是否为配置范围内的非负整数。
 *
 * @param value - 待提交的排序值
 * @returns 符合排序字段约束时为 true
 */
export function validSortOrder(value?: number): boolean {
    return value != null && Number.isInteger(value) && value >= sortOrderRule.min && value <= sortOrderRule.max
}

export * from '@shared/utils/validate'
