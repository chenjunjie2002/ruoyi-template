/**
 * 通用js方法封装处理
 * Copyright (c) 2019 ruoyi
 */

import {parseTime} from '@shared/ui-fields.js'
import {FORBIDDEN_CODE} from '@shared/error-code.js'
export {parseTime, formatAmount, formatPhone, formatPercent, fileSizeLabel} from '@shared/ui-fields.js'

// 表单重置
export function resetForm(refName: string): void {
    // @ts-ignore
    if ((this as any).$refs[refName]) {
        // @ts-ignore
        (this as any).$refs[refName].resetFields()
    }
}

// 添加日期范围
export function addDateRange(params: any, dateRange: string[], propName?: string): any {
    let search = params
    search.params = typeof (search.params) === 'object' && search.params !== null && !Array.isArray(search.params) ? search.params : {}
    dateRange = Array.isArray(dateRange) ? dateRange : []
    if (typeof (propName) === 'undefined') {
        search.params['beginTime'] = dateRange[0]
        search.params['endTime'] = dateRange[1]
    } else {
        search.params['begin' + propName] = dateRange[0]
        search.params['end' + propName] = dateRange[1]
    }
    return search
}

// 回显数据字典
export function selectDictLabel(datas: any, value: any): string {
    if (value === undefined) {
        return ""
    }
    const actions: string[] = []
    Object.keys(datas).some((key) => {
        if (datas[key].value == ('' + value)) {
            actions.push(datas[key].label)
            return true
        }
    })
    if (actions.length === 0) {
        actions.push(value)
    }
    return actions.join('')
}

// 回显数据字典（字符串、数组）
export function selectDictLabels(datas: any, value: any, separator?: string): string {
    if (value === undefined || value.length === 0) {
        return ""
    }
    if (Array.isArray(value)) {
        value = value.join(",")
    }
    const actions: string[] = []
    const currentSeparator = undefined === separator ? "," : separator
    const temp = value.split(currentSeparator)
    Object.keys(value.split(currentSeparator)).some((val) => {
        let match = false
        Object.keys(datas).some((key) => {
            if (datas[key].value == ('' + temp[val])) {
                actions.push(datas[key].label + currentSeparator)
                match = true
            }
        })
        if (!match) {
            actions.push(temp[val] + currentSeparator)
        }
    })
    return actions.join('').substring(0, actions.join('').length - 1)
}

// 字符串格式化(%s )
export function sprintf(str: string, ...args: any[]): string {
    let flag = true, i = 1
    str = str.replace(/%s/g, function () {
        const arg = args[i++]
        if (typeof arg === 'undefined') {
            flag = false
            return ''
        }
        return arg
    })
    return flag ? str : ''
}

// 转换字符串，undefined,null等转化为""
export function parseStrEmpty(str: any): string {
    if (!str || str == "undefined" || str == "null") {
        return ""
    }
    return str
}

// 数据合并
export function mergeRecursive(source: any, target: any): any {
    for (const p in target) {
        try {
            if (target[p].constructor == Object) {
                source[p] = mergeRecursive(source[p], target[p])
            } else {
                source[p] = target[p]
            }
        } catch (e) {
            source[p] = target[p]
        }
    }
    return source
}

/**
 * 构造树型结构数据
 * @param data 数据源
 * @param id id字段 默认 'id'
 * @param parentId 父节点字段 默认 'parentId'
 * @param children 孩子节点字段 默认 'children'
 */
export function handleTree(data: any[], id?: string, parentId?: string, children?: string): any[] {
    const config = {
        id: id || 'id',
        parentId: parentId || 'parentId',
        childrenList: children || 'children'
    }

    const childrenListMap: Record<string, any> = {}
    const tree: any[] = []
    for (const d of data) {
        const id = d[config.id]
        childrenListMap[id] = d
        if (!d[config.childrenList]) {
            d[config.childrenList] = []
        }
    }

    for (const d of data) {
        const parentId = d[config.parentId]
        const parentObj = childrenListMap[parentId]
        if (!parentObj) {
            tree.push(d)
        } else {
            parentObj[config.childrenList].push(d)
        }
    }
    return tree
}

/**
 * 参数处理
 * @param params  参数
 */
export function tansParams(params: Record<string, any>): string {
    let result = ''
    for (const propName of Object.keys(params)) {
        const value = params[propName]
        const part = encodeURIComponent(propName) + "="
        if (value !== null && value !== "" && typeof (value) !== "undefined") {
            if (typeof value === 'object') {
                for (const key of Object.keys(value)) {
                    if (value[key] !== null && value[key] !== "" && typeof (value[key]) !== 'undefined') {
                        const params = propName + '[' + key + ']'
                        const subPart = encodeURIComponent(params) + "="
                        result += subPart + encodeURIComponent(value[key]) + "&"
                    }
                }
            } else {
                result += part + encodeURIComponent(value) + "&"
            }
        }
    }
    return result
}

// 返回项目路径
export function getNormalPath(p: string): string {
    if (p.length === 0 || !p || p == 'undefined') {
        return p
    }
    let res = p.replace('//', '/')
    if (res[res.length - 1] === '/') {
        return res.slice(0, res.length - 1)
    }
    return res
}

// 验证是否为blob格式
export function blobValidate(data: Blob): boolean {
    return data.type.split(';')[0].trim().toLowerCase() !== 'application/json'
}


export function queryFailure(error: any): 'forbidden' | 'failed' {
    return Number(error?.response?.status ?? error?.code) === FORBIDDEN_CODE ? 'forbidden' : 'failed'
}

// 仅在一次查询完成后更新关键词，输入过程不改变当前结果的高亮。
export function useTableQuery() {
    const loading = ref(false)
    const failure = ref<'forbidden' | 'failed'>()
    const keywords = shallowRef<Record<string, unknown>>({})
    let last = 0

    async function loadTable<T>(params: any, fetchRows: () => Promise<T>, render: (result: T) => void, clear: () => void) {
        const request = ++last
        const applied = {...params}
        for (const [key, value] of Object.entries(params?.params ?? {})) {
            if (key.startsWith('filter')) applied[key.charAt(6).toLowerCase() + key.slice(7)] = value
        }
        loading.value = true
        failure.value = undefined
        try {
            const result = await fetchRows()
            if (request !== last) return
            render(result)
            keywords.value = applied
        } catch (error) {
            if (request !== last) return
            clear()
            failure.value = queryFailure(error)
        } finally {
            if (request === last) loading.value = false
        }
    }

    return {loading, failure, keywords, loadTable}
}
