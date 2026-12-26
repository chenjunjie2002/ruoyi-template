/**
 * 通用js方法封装处理
 * Copyright (c) 2019 ruoyi
 */

import {parseTime} from '@shared/ui-fields'
import {FORBIDDEN_CODE} from '@shared/error-code'

export {parseTime, formatAmount, formatPhone, formatPercent, fileSizeLabel} from '@shared/ui-fields'

// 根据字典值显示标签。无匹配时保留原值。
export function selectDictLabel(options: { label?: string, value?: string }[], value: unknown): string {
    if (value == null) return ''
    return options.find(item => item.value === String(value))?.label ?? String(value)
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

// 按字符串主键构造部门或菜单树。筛选后缺少可见父节点的记录单独展示。
export function handleTree<T extends { parentId?: string, children?: T[] }>(data: T[], key: keyof T): T[] {
    const items = data.map(row => ({...row, children: [] as T[]}))
    const index = new Map(items.map(row => [String(row[key]), row]))
    const roots: T[] = []
    for (const item of items) {
        const parent = item.parentId && index.get(item.parentId)
        if (parent && parent !== item) parent.children.push(item)
        else roots.push(item)
    }
    return roots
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
        for (const [key, value] of Object.entries(applied)) {
            if (/^filter[A-Z]/.test(key)) applied[key.charAt(6).toLowerCase() + key.slice(7)] = value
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
