import type {FormRule} from '@shared/utils/form'

export * from '@shared/utils/validate'

/** uni-forms 的单项校验配置。 */
export interface UniFormRule {
    /** 是否必填。 */
    required?: boolean
    /** 最少字符数。 */
    minLength?: number
    /** 最多字符数。 */
    maxLength?: number
    /** 字段格式校验。 */
    pattern?: RegExp
    /** 读取当前表单内容的关联字段校验。 */
    validateFunction?: (rule: unknown, value: string) => boolean
    /** 校验失败时的提示。 */
    errorMessage: string
}

/**
 * 将公共规则复制到 uni-forms 配置。其 required 不检查纯空白，需要另加格式判断。
 *
 * @param rules - 按优先级排列的共享规则
 * @returns 当前表单独享的校验配置
 */
export function uniRules(rules: readonly FormRule[]): UniFormRule[] {
    const result: UniFormRule[] = []
    for (const rule of rules) {
        const errorMessage: string = rule.message
        if ('required' in rule) {
            result.push({required: rule.required, errorMessage})
            if (rule.whitespace) result.push({pattern: /\S/, errorMessage})
        } else if ('pattern' in rule) {
            result.push({pattern: rule.pattern, errorMessage})
        } else {
            result.push({minLength: rule.min, maxLength: rule.max, errorMessage})
        }
    }
    return result
}
