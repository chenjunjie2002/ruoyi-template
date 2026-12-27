/** 前端校验大陆 11 位手机号码使用的格式。 */
export const mobilePattern: RegExp = /^1[3-9]\d{9}$/
/** 共享表单使用的邮箱格式校验规则。 */
export const emailPattern: RegExp = /^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/
/** 前端账号输入长度的上下限，含边界。 */
export const accountLength: { min: number; max: number } = {min: 2, max: 20}
/** 默认密码规则中允许输入的字符范围。 */
export const passwordPattern: RegExp = /^[^<>"'|\\]+$/
/** 前端密码输入长度的上下限，含边界。 */
export const passwordLength: { min: number; max: number } = {min: 6, max: 20}

/** 必填校验，纯文本可额外拒绝全部为空白的输入。 */
export interface RequiredRule {
    /** 当前字段必填。 */
    required: true
    /** 是否将纯空白视为空值。 */
    whitespace?: true
    /** 空值提示。 */
    message: string
}

/** 字段格式及对应的错误提示。 */
export interface PatternRule {
    /** 对完整输入进行校验的正则。 */
    pattern: RegExp
    /** 格式错误提示。 */
    message: string
}

/** 文本长度的闭区间及错误提示。 */
export interface LengthRule {
    /** 最短字符数。 */
    min: number
    /** 最长字符数。 */
    max: number
    /** 长度越界提示。 */
    message: string
}

/** 与表单组件和校验触发时机无关的字段规则。 */
export type FormRule = RequiredRule | PatternRule | LengthRule

/**
 * 生成字段的必填提示，密码等内容保留空格语义。
 *
 * @param label - 表单字段名
 * @returns 非空校验规则
 */
export function requiredRule(label: string): RequiredRule {
    return {required: true, message: label + '不能为空'}
}

/**
 * 生成不能只输入空格的文本规则。
 *
 * @param label - 表单字段名
 * @returns 非空白文本校验规则
 */
export function requiredText(label: string): RequiredRule {
    return {...requiredRule(label), whitespace: true}
}

/** 登录与注册的账号必填提示。 */
export const accountRequired: RequiredRule = {required: true, message: '请输入您的账号'}
/** 登录与注册的密码必填提示。 */
export const passwordRequired: RequiredRule = {required: true, message: '请输入您的密码'}
/** 注册时的确认密码必填提示。 */
export const confirmationRequired: RequiredRule = {required: true, message: '请再次输入您的密码'}
/** 启用图形验证码后使用的必填提示。 */
export const captchaRequired: RequiredRule = {required: true, message: '请输入验证码'}
/** 登录和解锁时快速定位空密码输入框的提示。 */
export const passwordPrompt: string = '请输入密码'
/** 两次密码不一致时的提示。 */
export const passwordMismatch: string = '两次输入的密码不一致'
/** 手机号码格式规则，是否必填由具体表单决定。 */
export const mobileRule: PatternRule = {pattern: mobilePattern, message: '请输入正确的手机号码'}
/** 邮箱格式规则，是否必填由具体表单决定。 */
export const emailRule: PatternRule = {pattern: emailPattern, message: '请输入正确的邮箱地址'}

/** 个人资料要求填写昵称、手机和邮箱，管理表单可单独使用格式规则。 */
export const profileRules: Record<'nickName' | 'phonenumber' | 'email', readonly FormRule[]> = {
    nickName: [requiredText('用户昵称')],
    phonenumber: [requiredRule('手机号码'), mobileRule],
    email: [requiredRule('邮箱地址'), emailRule]
}

/**
 * 按表单显示名称生成长度规则。
 *
 * @param label - 账号或密码字段名称
 * @param bounds - 包含首尾的长度限制
 * @returns 带有实际长度上下限的校验规则
 */
export function lengthRule(label: string, bounds: { min: number; max: number }): LengthRule {
    return {...bounds, message: label + '长度必须介于 ' + bounds.min + ' 和 ' + bounds.max + ' 之间'}
}

/** 注册账号按输入顺序检查必填及长度。 */
export const registerAccountRules: readonly FormRule[] = [accountRequired, lengthRule('用户账号', accountLength)]
/** 个人中心修改新密码时的长度限制。 */
export const newPasswordLength: LengthRule = lengthRule('新密码', passwordLength)

/**
 * 登录前和未指定策略的场景按默认密码字符限制校验。
 *
 * @see [PasswordRule.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/PasswordRule.java)
 */
export const defaultPasswordPolicy: '0' = '0'

/**
 * 密码策略编号对应的字符规则及校验提示。
 *
 * @see [PasswordRule.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/PasswordRule.java)
 */
const PWD_RULES: Record<string, PatternRule> = {
    [defaultPasswordPolicy]: {pattern: passwordPattern, message: '密码不能包含非法字符：< > " \' \\ |'},
    '1': {pattern: /^[0-9]+$/, message: '密码只能为数字（0-9）'},
    '2': {pattern: /^[a-zA-Z]+$/, message: '密码只能为英文字母（a-z、A-Z）'},
    '3': {pattern: /^(?=.*[a-zA-Z])(?=.*[0-9])[a-zA-Z0-9]+$/, message: '密码必须同时包含字母和数字'},
    '4': {
        pattern: /^(?=.*[A-Za-z])(?=.*\d)(?=.*[~!@#$%^&*()\-=_+])[A-Za-z\d~!@#$%^&*()\-=_+]+$/,
        message: '密码必须同时包含字母、数字和特殊字符（~!@#$%^&*()-=_+）'
    }
}

/**
 * 选择会话中的字符策略。注册和缺少配置的场景使用默认限制。
 *
 * @param code - 后端返回的密码策略编号
 * @returns 当前密码的字符规则和提示
 * @see [PasswordRule.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/PasswordRule.java)
 */
export function passwordPolicy(code: string = defaultPasswordPolicy): PatternRule {
    return Object.prototype.hasOwnProperty.call(PWD_RULES, code) ? PWD_RULES[code] : PWD_RULES[defaultPasswordPolicy]
}

/** 注册使用默认密码字符策略，不读取已登录用户的会话。 */
export const registerPasswordRules: readonly FormRule[] = [passwordRequired, lengthRule('用户密码', passwordLength), passwordPolicy()]

/**
 * 保留密码原文逐字符比较，不裁剪空格。
 *
 * @param password - 首次输入的密码
 * @param confirmation - 再次输入的密码
 * @returns 两次输入是否完全相同
 */
export function samePassword(password: string | undefined, confirmation: string): boolean {
    return password === confirmation
}

/**
 * 按表单规则顺序校验单个字段。可选字段为空时跳过长度和格式检查。
 *
 * @param value - 页面按提交口径准备的文本
 * @param rules - 按提示优先级排列的规则
 * @returns 第一条错误提示，校验通过时返回空串
 */
export function fieldError(value: string, rules: readonly FormRule[]): string {
    for (const rule of rules) {
        if ('required' in rule) {
            if (!(rule.whitespace ? value.trim() : value)) return rule.message
        } else if (value && ('pattern' in rule ? !rule.pattern.test(value) : value.length < rule.min || value.length > rule.max)) {
            return rule.message
        }
    }
    return ''
}
