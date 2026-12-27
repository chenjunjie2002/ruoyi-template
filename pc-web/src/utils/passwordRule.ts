import type {ComputedRef, Ref} from 'vue'
import type {FormItemRule} from 'element-plus'
import {
    defaultPasswordPolicy, fieldError, lengthRule, newPasswordLength, passwordLength, passwordPolicy,
    registerPasswordRules, requiredRule, type LengthRule
} from '@shared/utils/form'
import {formRules} from '@/utils/validate'
import cache from '@/plugins/cache'

/** 当前会话的密码字符策略编号，优先读取用户信息缓存。 */
const pwdChrType: Ref<string> = ref<string>(cache.session.get('pwrChrtype') || defaultPasswordPolicy)

/** 依据登录账号的密码字符策略生成的 PC 表单校验规则。 */
interface PasswordRules {
    /**
     * 用户资料接口返回的字符策略，0 默认，1 纯数字，2 纯字母，3 数字加字母，4 另需特殊字符
     *
     * @see {@link passwordPolicy}
     * @see [PasswordRule.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/PasswordRule.java)
     */
    pwdChrType: Ref<string>
    /** 管理员设置密码时使用的表单规则 */
    pwdValidator: ComputedRef<FormItemRule[]>
    /** 个人中心修改密码使用的表单规则 */
    infoPwdValidator: ComputedRef<FormItemRule[]>
    /** 注册账号时使用的表单规则 */
    registerPwdValidator: ComputedRef<FormItemRule[]>
    /**
     * 按默认字符限制及长度校验弹窗中的密码。
     *
     * @param value - 输入的密码
     * @returns 校验通过时为 true，否则为提示文本
     */
    pwdPromptValidator(value: string): string | true
}

/**
 * 从会话缓存读取当前账号的字符策略，组装不同密码表单的校验规则。
 *
 * @returns 策略编号、密码规则和弹窗校验函数
 */
export function usePasswordRule(): PasswordRules {
    const bounds: LengthRule = lengthRule('密码', passwordLength)
    const pwdValidator: ComputedRef<FormItemRule[]> = computed<FormItemRule[]>((): FormItemRule[] =>
        formRules([requiredRule('密码'), bounds, passwordPolicy(pwdChrType.value)]))
    const infoPwdValidator: ComputedRef<FormItemRule[]> = computed<FormItemRule[]>((): FormItemRule[] =>
        formRules([requiredRule('新密码'), newPasswordLength, passwordPolicy(pwdChrType.value)]))
    const registerPwdValidator: ComputedRef<FormItemRule[]> = computed<FormItemRule[]>((): FormItemRule[] => formRules(registerPasswordRules))

    function pwdPromptValidator(value: string): string | true {
        if (!value) return bounds.message
        return fieldError(value, [bounds, passwordPolicy()]) || true
    }

    return {
        pwdChrType,
        pwdValidator,
        infoPwdValidator,
        pwdPromptValidator,
        registerPwdValidator
    }
}
