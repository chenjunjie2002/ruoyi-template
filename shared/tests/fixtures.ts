import {randomBytes, randomInt} from 'node:crypto'

/** 两端路由参数表单必须拒绝的非对象及不完整 JSON。 */
export const invalidMenuQueries: readonly string[] = ['tab=1', '[]', 'null', '"文本"', 'true', 'false', '1', '{"tab":', '{"bad":}']

/** 超出后端有符号整数上限的原始排序文本，覆盖刚越界和十位溢出。 */
export const overflowOrders: readonly string[] = ['2147483648', '10000000000']

/**
 * 生成一次隔离测试使用的记录前缀，给派生账号保留长度余量。
 *
 * @returns 以 qa 开头的随机标识
 */
export function testId(): string {
    return 'qa' + randomBytes(4).toString('hex')
}

/**
 * 生成仅供隔离环境临时账号使用的密码。
 *
 * @returns 包含字母、数字和特殊字符的随机密码
 */
export function generatedPassword(): string {
    return 'Qa!' + randomBytes(6).toString('hex') + '1'
}

/**
 * 为用户表单生成符合大陆手机格式的占位值，禁止用于发送短信。
 *
 * @returns 十一位号码文本
 */
export function testPhone(): string {
    return '139' + String(randomInt(100_000_000)).padStart(8, '0')
}

/**
 * 为测试账号使用不可投递的邮箱。
 *
 * @param id - 当前测试记录的标识
 * @returns 与记录关联的邮箱文本
 */
export function testEmail(id: string): string {
    return id + '@example.invalid'
}
