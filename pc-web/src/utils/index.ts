import {parseTime} from './ruoyi'

/**
 * 将表格中的日期值按本地时间格式化到秒。
 *
 * @param cellValue - 日期对象、日期文本或毫秒时间戳
 * @returns 年、月、日和时分秒组成的文本，空值返回空字符串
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
 * 将时间戳显示为相对时间，两天及更早的时间改用日期文本。
 *
 * @param time - 十位秒时间戳或毫秒时间戳
 * @param option - 较早日期使用的可选格式
 * @returns 相对时间或格式化日期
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
 * 解析地址中最后一个问号后的查询参数。
 *
 * @param url - 待解析地址，省略时取当前浏览器地址
 * @returns 解码后的参数对象，同名参数保留后出现的值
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
 * 估算文本按 UTF-8 编码后的字节数。
 *
 * @param str - 原始文本
 * @returns 编码所占字节数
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
 * 从数组中移除空值及其他布尔判断为假的项。
 *
 * @param actual - 原始数组
 * @returns 保留真值项及原有顺序的新数组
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
 * 编码对象中的查询参数，忽略值为 undefined 的项。
 *
 * @param json - 键和值均需参与 URL 编码的参数对象
 * @returns 不含问号的查询字符串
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
 * 从带查询字符串的地址中还原参数。
 *
 * @param url - 需要解析的地址
 * @returns 解码后的键值映射，没有查询段时为空对象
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
 * 使用临时 DOM 节点提取 HTML 中的文本。
 *
 * @param val - HTML 片段
 * @returns 去除标签后的可读文本
 */
export function html2Text(val: string): string {
    const div: HTMLDivElement = document.createElement('div')
    div.innerHTML = val
    return div.textContent || div.innerText || ''
}

/**
 * 递归合并对象属性，遇到来源数组时复制该数组。
 *
 * @param target - 接收合并数据的对象
 * @param source - 优先采用的来源数据
 * @returns 写入后的对象或数组副本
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
 * 切换指定元素的样式类。
 *
 * @param element - 目标元素
 * @param className - 需要切换的类名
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
 * 计算默认日期筛选区间使用的时间戳。
 *
 * @param type - 传 start 取起始时间，省略时取当天零点
 * @returns 起始值为当前时刻前九十天，其他值为当天本地零点，单位为毫秒
 */
export function getTime(type?: string): number {
    if (type === 'start') {
        return new Date().getTime() - 3600 * 1000 * 24 * 90
    } else {
        return new Date(new Date().toDateString()).getTime()
    }
}

/**
 * 递归复制简单对象和数组，适用于不含循环引用的普通数据。
 *
 * @param source - 需要复制的普通对象或数组
 * @returns 按可枚举键复制的数据，不保留特殊类型原型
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
 * 去除重复数组元素，保留首次出现顺序。
 *
 * @param arr - 待去重的数据
 * @returns 去重后的新数组
 */
export function uniqueArr<T>(arr: T[]): T[] {
    return Array.from(new Set<T>(arr))
}

/**
 * 将随机数和时间戳组合为临时标识。
 *
 * @returns 用于界面元素的三十二进制标识文本
 */
export function createUniqueString(): string {
    const timestamp: string = +new Date() + ''
    const randomNum: string = parseInt((1 + Math.random()) * 65536 + '') + ''
    return (+(randomNum + timestamp)).toString(32)
}

/**
 * 检查元素是否拥有指定样式类。
 *
 * @param ele - 目标元素
 * @param cls - 需要查找的类名
 * @returns 类名完整匹配时为 true
 */
export function hasClass(ele: HTMLElement, cls: string): boolean {
    return !!ele.className.match(new RegExp('(\\s|^)' + cls + '(\\s|$)'))
}

/**
 * 给元素追加尚未包含的样式类。
 *
 * @param ele - 目标元素
 * @param cls - 待添加的类名
 */
export function addClass(ele: HTMLElement, cls: string): void {
    if (!hasClass(ele, cls)) ele.className += ' ' + cls
}

/**
 * 从元素上移除指定样式类。
 *
 * @param ele - 目标元素
 * @param cls - 待移除的类名
 */
export function removeClass(ele: HTMLElement, cls: string): void {
    if (hasClass(ele, cls)) {
        const reg: RegExp = new RegExp('(\\s|^)' + cls + '(\\s|$)')
        ele.className = ele.className.replace(reg, ' ')
    }
}

/**
 * 为逗号分隔的名称列表生成快速匹配函数。
 *
 * @param str - 由逗号分隔的名称
 * @param expectsLowerCase - 匹配前是否把输入转换为小写
 * @returns 按给定名称检查是否命中的函数
 */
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

/** 生成 Vue 组件脚本时的默认导出前缀。 */
export const exportDefault: string = 'export default '

/** 格式化生成代码时使用的缩进与换行配置。 */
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
/**
 * 将开头和空格后的首个小写英文字母改为大写。
 *
 * @param str - 原始文本
 * @returns 转换后的文本
 */
export function titleCase(str: string): string {
    return str.replace(/( |^)[a-z]/g, (L: string): string => L.toUpperCase())
}

// 下划转驼峰
/**
 * 将下划线后的英文小写字母转换为大写并移除对应下划线。
 *
 * @param str - 以下划线分隔的名称
 * @returns 驼峰形式的名称
 */
export function camelCase(str: string): string {
    return str.replace(/_[a-z]/g, (str1: string): string => str1.substr(-1).toUpperCase())
}

/**
 * 判断选项文本能否作为十进制数保存，保留前导零和超出安全整数范围的标识为字符串。
 *
 * @param str - 需要检查的字符串
 * @returns 符合数值格式且整数部分在安全范围内时为 true
 */
export function isNumberStr(str: string): boolean {
    return /^[+-]?(0|[1-9]\d*)(\.\d+)?$/.test(str) && Math.abs(Number(str)) <= Number.MAX_SAFE_INTEGER
}
