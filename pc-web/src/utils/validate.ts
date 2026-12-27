import {maxSortOrder} from '@shared/ui-fields'

// 表单和行内排序共用同一整数约束，不由数字框自动截断或四舍五入。
export const sortOrderRule: { required: boolean; type: 'integer'; min: number; max: 2147483647; message: string; trigger: string } = {
    required: true, type: 'integer' as const, min: 0, max: maxSortOrder,
    message: '排序必须为 0 到 ' + maxSortOrder + ' 的整数', trigger: 'blur'
}

export function validSortOrder(value?: number): boolean {
    return value != null && Number.isInteger(value) && value >= sortOrderRule.min && value <= sortOrderRule.max
}

/**
 * 路径匹配器
 * @param pattern
 * @param path
 * @returns {Boolean}
 */
export function isPathMatch(pattern: string, path: string): boolean {
    const regexPattern: string = pattern
        .replace(/([.+^${}()|\[\]\\])/g, '\\$1')
        .replace(/\*\*/g, '__DOUBLE_STAR__')
        .replace(/\*/g, '[^/]*')
        .replace(/__DOUBLE_STAR__/g, '.*')
        .replace(/\?/g, '[^/]')
    const regex: RegExp = new RegExp(`^${regexPattern}$`)
    return regex.test(path)
}

/**
 * 判断value字符串是否为空
 * @param value
 * @returns {Boolean}
 */
export function isEmpty(value: unknown): boolean {
    return value == null || value == "" || value == undefined || value == "undefined"
}

/**
 * 判断url是否是http或https
 * @param url
 * @returns {Boolean}
 */
export function isHttp(url: string): boolean {
    return url.indexOf('http://') !== -1 || url.indexOf('https://') !== -1
}

/**
 * 判断path是否为外链
 * @param path
 * @returns {Boolean}
 */
export function isExternal(path: string): boolean {
    return /^(https?:|mailto:|tel:)/.test(path)
}

/**
 * @param str
 * @returns {Boolean}
 */
export function validUsername(str: string): boolean {
    const valid_map: string[] = ['admin', 'editor']
    return valid_map.indexOf(str.trim()) >= 0
}

/**
 * @param url
 * @returns {Boolean}
 */
export function validURL(url: string): boolean {
    const reg: RegExp = /^(https?|ftp):\/\/([a-zA-Z0-9.-]+(:[a-zA-Z0-9.&%$-]+)*@)*((25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9][0-9]?)(\.(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])){3}|([a-zA-Z0-9-]+\.)*[a-zA-Z0-9-]+\.(com|edu|gov|int|mil|net|org|biz|arpa|info|name|pro|aero|coop|museum|[a-zA-Z]{2}))(:[0-9]+)*(\/($|[a-zA-Z0-9.,?'\\+&%$#=~_-]+))*$/
    return reg.test(url)
}

/**
 * @param str
 * @returns {Boolean}
 */
export function validLowerCase(str: string): boolean {
    const reg: RegExp = /^[a-z]+$/
    return reg.test(str)
}

/**
 * @param str
 * @returns {Boolean}
 */
export function validUpperCase(str: string): boolean {
    const reg: RegExp = /^[A-Z]+$/
    return reg.test(str)
}

/**
 * @param str
 * @returns {Boolean}
 */
export function validAlphabets(str: string): boolean {
    const reg: RegExp = /^[A-Za-z]+$/
    return reg.test(str)
}

/**
 * @param email
 * @returns {Boolean}
 */
export function validEmail(email: string): boolean {
    const reg: RegExp = /^(([^<>()\[\]\\.,;:\s@"]+(\.[^<>()\[\]\\.,;:\s@"]+)*)|(".+"))@((\[[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\])|(([a-zA-Z\-0-9]+\.)+[a-zA-Z]{2,}))$/
    return reg.test(email)
}

/**
 * @param str
 * @returns {Boolean}
 */
export function isString(str: unknown): boolean {
    return typeof str === 'string' || str instanceof String
}

/**
 * @param arg
 * @returns {Boolean}
 */
export function isArray(arg: unknown): boolean {
    if (typeof Array.isArray === 'undefined') {
        return Object.prototype.toString.call(arg) === '[object Array]'
    }
    return Array.isArray(arg)
}
