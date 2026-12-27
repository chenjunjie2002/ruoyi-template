import {parseTime} from './ruoyi'

/**
 * 表格时间格式化
 */
export function formatDate(cellValue: string | number | Date | null | undefined): string {
    if (cellValue == null || cellValue == "") return ""
    const date: Date = new Date(cellValue)
    const year: number = date.getFullYear()
    const month: string | number = date.getMonth() + 1 < 10 ? '0' + (date.getMonth() + 1) : date.getMonth() + 1
    const day: string | number = date.getDate() < 10 ? '0' + date.getDate() : date.getDate()
    const hours: string | number = date.getHours() < 10 ? '0' + date.getHours() : date.getHours()
    const minutes: string | number = date.getMinutes() < 10 ? '0' + date.getMinutes() : date.getMinutes()
    const seconds: string | number = date.getSeconds() < 10 ? '0' + date.getSeconds() : date.getSeconds()
    return year + '-' + month + '-' + day + ' ' + hours + ':' + minutes + ':' + seconds
}

/**
 * @param time
 * @param option
 * @returns {string}
 */
export function formatTime(time: number | string, option?: string): string {
    if (('' + time).length === 10) {
        time = parseInt(time as string) * 1000
    } else {
        time = +time
    }
    const d: Date = new Date(time)
    const now: number = Date.now()

    const diff: number = (now - d.getTime()) / 1000

    if (diff < 30) {
        return '刚刚'
    } else if (diff < 3600) {
        // less 1 hour
        return Math.ceil(diff / 60) + '分钟前'
    } else if (diff < 3600 * 24) {
        return Math.ceil(diff / 3600) + '小时前'
    } else if (diff < 3600 * 24 * 2) {
        return '1天前'
    }
    if (option) {
        return parseTime(time, option) || ''
    } else {
        return (
            d.getMonth() +
            1 +
            '月' +
            d.getDate() +
            '日' +
            d.getHours() +
            '时' +
            d.getMinutes() +
            '分'
        )
    }
}

/**
 * @param url
 * @returns {Object}
 */
export function getQueryObject(url?: string | null): Record<string, string> {
    url = url == null ? window.location.href : url
    const search: string = url.substring(url.lastIndexOf('?') + 1)
    const obj: Record<string, string> = {}
    const reg: RegExp = /([^?&=]+)=([^?&=]*)/g
    search.replace(reg, (rs: string, $1: string, $2: string): string => {
        const name: string = decodeURIComponent($1)
        let val: string = decodeURIComponent($2)
        val = String(val)
        obj[name] = val
        return rs
    })
    return obj
}

/**
 * @param input value
 * @returns {number} output value
 */
export function byteLength(str: string): number {
    // returns the byte length of an utf8 string
    let s: number = str.length
    for (let i: number = str.length - 1; i >= 0; i--) {
        const code: number = str.charCodeAt(i)
        if (code > 0x7f && code <= 0x7ff) s++
        else if (code > 0x7ff && code <= 0xffff) s += 2
        if (code >= 0xDC00 && code <= 0xDFFF) i--
    }
    return s
}

/**
 * @param actual
 * @returns {Array}
 */
export function cleanArray<T>(actual: T[]): T[] {
    const newArray: T[] = []
    for (let i: number = 0; i < actual.length; i++) {
        if (actual[i]) {
            newArray.push(actual[i])
        }
    }
    return newArray
}

/**
 * @param json
 * @returns {Array}
 */
export function param(json: Record<string, string | number | boolean | undefined>): string {
    if (!json) return ''
    return cleanArray(
        Object.keys(json).map((key: string): string => {
            if (json[key] === undefined) return ''
            return encodeURIComponent(key) + '=' + encodeURIComponent(json[key])
        })
    ).join('&')
}

/**
 * @param url
 * @returns {Object}
 */
export function param2Obj(url: string): Record<string, string> {
    const search: string = decodeURIComponent(url.split('?')[1]).replace(/\+/g, ' ')
    if (!search) {
        return {}
    }
    const obj: Record<string, string> = {}
    const searchArr: string[] = search.split('&')
    searchArr.forEach((v: string): void => {
        const index: number = v.indexOf('=')
        if (index !== -1) {
            const name: string = v.substring(0, index)
            const val: string = v.substring(index + 1, v.length)
            obj[name] = val
        }
    })
    return obj
}

/**
 * @param val
 * @returns {string}
 */
export function html2Text(val: string): string {
    const div: HTMLDivElement = document.createElement('div')
    div.innerHTML = val
    return div.textContent || div.innerText || ''
}

/**
 * Merges two objects, giving the last one precedence
 * @param target
 * @param source
 * @returns {Object}
 */
export function objectMerge(target: unknown, source: object | null): Record<string, unknown> | unknown[] {
    if (typeof target !== 'object') {
        target = {}
    }
    if (Array.isArray(source)) {
        return source.slice()
    }
    const fields: Record<string, unknown> = source as Record<string, unknown>
    const result: Record<string, unknown> = target as Record<string, unknown>
    Object.keys(fields).forEach((property: string): void => {
        const sourceProperty: unknown = fields[property]
        if (typeof sourceProperty === 'object') {
            result[property] = objectMerge(result[property], sourceProperty)
        } else {
            result[property] = sourceProperty
        }
    })
    return result
}

/**
 * @param element
 * @param className
 */
export function toggleClass(element: HTMLElement, className: string): void {
    if (!element || !className) {
        return
    }
    let classString: string = element.className
    const nameIndex: number = classString.indexOf(className)
    if (nameIndex === -1) {
        classString += ' ' + className
    } else {
        classString =
            classString.substr(0, nameIndex) +
            classString.substr(nameIndex + className.length)
    }
    element.className = classString
}

/**
 * @param type
 * @returns {Date}
 */
export function getTime(type?: string): number {
    if (type === 'start') {
        return new Date().getTime() - 3600 * 1000 * 24 * 90
    } else {
        return new Date(new Date().toDateString()).getTime()
    }
}

/**
 * This is just a simple version of deep copy
 * Has a lot of edge cases bug
 * If you want to use a perfect deep copy, use lodash's _.cloneDeep
 * @param source
 * @returns {Object}
 */
export function deepClone<T>(source: T): T {
    if (!source && typeof source !== 'object') {
        throw new Error('error arguments')
    }
    const input: Record<string, unknown> = source as Record<string, unknown>
    const targetObj: object = input.constructor === Array ? [] : {}
    Object.keys(input).forEach((keys: string): void => {
        if (input[keys] && typeof input[keys] === 'object') {
            Reflect.set(targetObj, keys, deepClone(input[keys]))
        } else {
            Reflect.set(targetObj, keys, input[keys])
        }
    })
    return targetObj as T
}

/**
 * @param arr
 * @returns {Array}
 */
export function uniqueArr<T>(arr: T[]): T[] {
    return Array.from(new Set<T>(arr))
}

/**
 * @returns {string}
 */
export function createUniqueString(): string {
    const timestamp: string = +new Date() + ''
    const randomNum: string = parseInt((1 + Math.random()) * 65536 + '') + ''
    return (+(randomNum + timestamp)).toString(32)
}

/**
 * Check if an element has a class
 * @param elm
 * @param cls
 * @returns {boolean}
 */
export function hasClass(ele: HTMLElement, cls: string): boolean {
    return !!ele.className.match(new RegExp('(\\s|^)' + cls + '(\\s|$)'))
}

/**
 * Add class to element
 * @param ele
 * @param cls
 */
export function addClass(ele: HTMLElement, cls: string): void {
    if (!hasClass(ele, cls)) ele.className += ' ' + cls
}

/**
 * Remove class from element
 * @param ele
 * @param cls
 */
export function removeClass(ele: HTMLElement, cls: string): void {
    if (hasClass(ele, cls)) {
        const reg: RegExp = new RegExp('(\\s|^)' + cls + '(\\s|$)')
        ele.className = ele.className.replace(reg, ' ')
    }
}

export function makeMap(str: string, expectsLowerCase?: boolean): (val: string) => boolean {
    const map: Record<string, boolean> = Object.create(null)
    const list: string[] = str.split(',')
    for (let i: number = 0; i < list.length; i++) {
        map[list[i]] = true
    }
    return expectsLowerCase
        ? (val: string): boolean => map[val.toLowerCase()]
        : (val: string): boolean => map[val]
}

export const exportDefault: string = 'export default '

export const beautifierConf: Record<string, Record<string, string | number | boolean | string[]>> = {
    html: {
        indent_size: '2',
        indent_char: ' ',
        max_preserve_newlines: '-1',
        preserve_newlines: false,
        keep_array_indentation: false,
        break_chained_methods: false,
        indent_scripts: 'separate',
        brace_style: 'end-expand',
        space_before_conditional: true,
        unescape_strings: false,
        jslint_happy: false,
        end_with_newline: true,
        wrap_line_length: '110',
        indent_inner_html: true,
        comma_first: false,
        e4x: true,
        indent_empty_lines: true
    },
    js: {
        indent_size: '2',
        indent_char: ' ',
        max_preserve_newlines: '-1',
        preserve_newlines: false,
        keep_array_indentation: false,
        break_chained_methods: false,
        indent_scripts: 'normal',
        brace_style: 'end-expand',
        space_before_conditional: true,
        unescape_strings: false,
        jslint_happy: true,
        end_with_newline: true,
        wrap_line_length: '110',
        indent_inner_html: true,
        comma_first: false,
        e4x: true,
        indent_empty_lines: true
    }
}

// 首字母大小
export function titleCase(str: string): string {
    return str.replace(/( |^)[a-z]/g, (L: string): string => L.toUpperCase())
}

// 下划转驼峰
export function camelCase(str: string): string {
    return str.replace(/_[a-z]/g, (str1: string): string => str1.substr(-1).toUpperCase())
}

export function isNumberStr(str: string): boolean {
    return /^[+-]?(0|([1-9]\d*))(\.\d+)?$/g.test(str)
}
