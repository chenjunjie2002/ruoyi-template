/**
 * 按通配模式匹配完整路径，单星号和问号均不跨路径段。
 *
 * @param pattern - 可包含单星号、双星号和问号的路径模式
 * @param path - 待匹配路径
 * @returns 路径是否符合指定模式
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
 * 按表单的宽松比较规则检查空值。
 *
 * @param value - 待判断的输入值
 * @returns 空值、与空字符串相等的值或文本 undefined 返回 true
 */
export function isEmpty(value: unknown): boolean {
    return value == null || value == "" || value == undefined || value == "undefined"
}

/**
 * 检查文本是否含有 HTTP 或 HTTPS 协议前缀。
 *
 * @param url - 地址文本
 * @returns 是否包含小写协议及双斜杠
 */
export function isHttp(url: string): boolean {
    return url.indexOf('http://') !== -1 || url.indexOf('https://') !== -1
}

/**
 * 识别网页、邮件和电话外链。
 *
 * @param path - 待解析的地址
 * @returns 是否以受支持的外部协议开头
 */
export function isExternal(path: string): boolean {
    return /^(https?:|mailto:|tel:)/.test(path)
}

/**
 * 检查示例账号名称。
 *
 * @param str - 输入的账号
 * @returns 去除首尾空白后为 admin 或 editor 时返回 true
 */
export function validUsername(str: string): boolean {
    const valid_map: string[] = ['admin', 'editor']
    return valid_map.indexOf(str.trim()) >= 0
}

/**
 * 校验 HTTP、HTTPS 或 FTP 地址格式。
 *
 * @param url - 待检查的地址
 * @returns 地址是否符合内置格式规则
 */
export function validURL(url: string): boolean {
    const reg: RegExp = /^(https?|ftp):\/\/([a-zA-Z0-9.-]+(:[a-zA-Z0-9.&%$-]+)*@)*((25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9][0-9]?)(\.(25[0-5]|2[0-4][0-9]|1[0-9]{2}|[1-9]?[0-9])){3}|([a-zA-Z0-9-]+\.)*[a-zA-Z0-9-]+\.(com|edu|gov|int|mil|net|org|biz|arpa|info|name|pro|aero|coop|museum|[a-zA-Z]{2}))(:[0-9]+)*(\/($|[a-zA-Z0-9.,?'\\+&%$#=~_-]+))*$/
    return reg.test(url)
}

/**
 * 检查是否仅包含小写英文字母。
 *
 * @param str - 待检查文本
 * @returns 非空且全部为小写字母时返回 true
 */
export function validLowerCase(str: string): boolean {
    const reg: RegExp = /^[a-z]+$/
    return reg.test(str)
}

/**
 * 检查是否仅包含大写英文字母。
 *
 * @param str - 待检查文本
 * @returns 非空且全部为大写字母时返回 true
 */
export function validUpperCase(str: string): boolean {
    const reg: RegExp = /^[A-Z]+$/
    return reg.test(str)
}

/**
 * 检查是否仅包含英文字母。
 *
 * @param str - 待检查文本
 * @returns 非空且全部为英文字母时返回 true
 */
export function validAlphabets(str: string): boolean {
    const reg: RegExp = /^[A-Za-z]+$/
    return reg.test(str)
}

/**
 * 校验电子邮箱格式。
 *
 * @param email - 待检查的邮箱
 * @returns 是否匹配邮箱格式规则
 */
export function validEmail(email: string): boolean {
    const reg: RegExp = /^(([^<>()\[\]\\.,;:\s@"]+(\.[^<>()\[\]\\.,;:\s@"]+)*)|(".+"))@((\[[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\])|(([a-zA-Z\-0-9]+\.)+[a-zA-Z]{2,}))$/
    return reg.test(email)
}

/**
 * 判断输入是否为字符串原始值或字符串包装对象。
 *
 * @param str - 待检查的值
 * @returns 输入是否为字符串类型
 */
export function isString(str: unknown): str is string | String {
    return typeof str === 'string' || str instanceof String
}

/**
 * 判断输入是否为数组。
 *
 * @param arg - 待检查的值
 * @returns 输入是数组时为 true
 */
export function isArray(arg: unknown): boolean {
    if (typeof Array.isArray === 'undefined') {
        return Object.prototype.toString.call(arg) === '[object Array]'
    }
    return Array.isArray(arg)
}
