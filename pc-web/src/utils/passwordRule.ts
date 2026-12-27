import type {ComputedRef, Ref} from 'vue'
import type {FormItemRule} from 'element-plus'
/**
 * 密码强度规则
 * 根据参数 chrtype 动态生成校验规则
 *
 * chrtype 说明：
 *   0 - 任意字符（默认）
 *   1 - 纯数字（0-9）
 *   2 - 纯字母（a-z / A-Z）
 *   3 - 字母 + 数字（必须同时包含）
 *   4 - 字母 + 数字 + 特殊字符（必须同时包含，特殊字符：~!@#$%^&*()-=_+）
 */

import {passwordLength, passwordPattern} from '@shared/ui-fields'
import cache from '@/plugins/cache'

// 密码限制类型
const pwdChrType: Ref<string> = ref<string>(cache.session.get('pwrChrtype') || '0')

// 各类型对应的正则、错误提示
const PWD_RULES: Record<string, { pattern: RegExp; message: string }> = {
    '0': {pattern: passwordPattern, message: '密码不能包含非法字符：< > " \' \\ |'},
    '1': {pattern: /^[0-9]+$/, message: '密码只能为数字（0-9）'},
    '2': {pattern: /^[a-zA-Z]+$/, message: '密码只能为英文字母（a-z、A-Z）'},
    '3': {pattern: /^(?=.*[a-zA-Z])(?=.*[0-9])[a-zA-Z0-9]+$/, message: '密码必须同时包含字母和数字'},
    '4': {
        pattern: /^(?=.*[A-Za-z])(?=.*\d)(?=.*[~!@#$%^&*()\-=_+])[A-Za-z\d~!@#$%^&*()\-=_+]+$/,
        message: '密码必须同时包含字母、数字和特殊字符（~!@#$%^&*()-=_+）'
    }
}

interface PasswordRules {
    pwdChrType: Ref<string>
    pwdValidator: ComputedRef<FormItemRule[]>
    infoPwdValidator: ComputedRef<FormItemRule[]>
    registerPwdValidator: ComputedRef<FormItemRule[]>
    pwdPromptValidator(value: string): string | true
}

export function usePasswordRule(): PasswordRules {
    // 默认密码校验
    const pwdValidator: ComputedRef<FormItemRule[]> = computed<FormItemRule[]>((): FormItemRule[] => {
        const rule: { pattern: RegExp; message: string } = PWD_RULES[pwdChrType.value] || PWD_RULES['0']
        return [
            {required: true, message: '密码不能为空', trigger: 'blur'},
            {...passwordLength, message: '密码长度必须介于 6 和 20 之间', trigger: 'blur'},
            {pattern: rule.pattern, message: rule.message, trigger: 'blur'}
        ]
    })
    // 校验prompt的inputValidator函数
    const pwdPromptValidator: (value: string) => string | true = (value: string): string | true => {
        const rule: { pattern: RegExp; message: string } = PWD_RULES['0']
        if (!value || value.length < passwordLength.min || value.length > passwordLength.max) {
            return '密码长度必须介于 6 和 20 之间'
        }
        if (!rule.pattern.test(value)) {
            return rule.message
        }
        return true
    }
    // 个人中心密码校验
    const infoPwdValidator: ComputedRef<FormItemRule[]> = computed<FormItemRule[]>((): FormItemRule[] => {
        const rule: { pattern: RegExp; message: string } = PWD_RULES[pwdChrType.value] || PWD_RULES['0']
        return [
            {required: true, message: '新密码不能为空', trigger: 'blur'},
            {...passwordLength, message: '新密码长度必须介于 6 和 20 之间', trigger: 'blur'},
            {pattern: rule.pattern, message: rule.message, trigger: 'blur'}
        ]
    })
    // 注册页面密码校验
    const registerPwdValidator: ComputedRef<FormItemRule[]> = computed<FormItemRule[]>((): FormItemRule[] => {
        const rule: { pattern: RegExp; message: string } = PWD_RULES['0']
        return [
            {required: true, message: '请输入您的密码', trigger: 'blur'},
            {...passwordLength, message: '用户密码长度必须介于 6 和 20 之间', trigger: 'blur'},
            {pattern: rule.pattern, message: rule.message, trigger: 'blur'}
        ]
    })

    return {
        pwdChrType,
        pwdValidator,
        infoPwdValidator,
        pwdPromptValidator,
        registerPwdValidator
    }
}
