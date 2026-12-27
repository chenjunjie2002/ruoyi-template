import type {FormItemRule} from 'element-plus'
import {sortOrderConstraint} from '@shared/ui-fields'
import {passwordMismatch, requiredText, samePassword, type FormRule} from '@shared/utils/form'

export {validSortOrder} from '@shared/ui-fields'
export * from '@shared/utils/validate'

/** 表单排序字段失焦时按共享整数范围校验。 */
export const sortOrderRule: ReturnType<typeof sortOrderConstraint> & { trigger: string } = {...sortOrderConstraint('排序'), trigger: 'blur'}

/**
 * 为 Element Plus 复制规则，格式可额外在输入变化时校验。
 *
 * @param rules - 共享字段校验规则
 * @param onChange - 是否在输入变化时也校验格式
 * @returns 当前表单独享的规则数组
 */
export function formRules(rules: readonly FormRule[], onChange: boolean = false): FormItemRule[] {
    return rules.map((rule: FormRule): FormItemRule => ({
        ...rule, trigger: onChange && 'pattern' in rule ? ['blur', 'change'] : 'blur'
    }))
}

/**
 * 创建失焦时检查非空白文本的字段规则。
 *
 * @param label - 字段名称
 * @returns 单个必填规则
 */
export function requiredInput(label: string): FormItemRule {
    return {...requiredText(label), trigger: 'blur'}
}

/**
 * 每次校验时读取当前密码，避免捕获已过期的表单内容。
 *
 * @param current - 首次输入的密码读取函数
 * @returns Element Plus 的确认密码校验规则
 */
export function confirmPasswordRule(current: () => string | undefined): FormItemRule {
    return {
        required: true,
        trigger: 'blur',
        validator: (_rule: unknown, value: string): boolean => samePassword(current(), value),
        message: passwordMismatch
    }
}
