import type {Ref, ShallowRef} from 'vue'
/**
 * 通用js方法封装处理
 * Copyright (c) 2019 ruoyi
 */

import {useTableQuery as useSharedQuery, type TableQuery as SharedQuery} from '@shared/hooks/useTableQuery'
import type {QueryFailure} from '@shared/utils/query'
export {queryFailure} from '@shared/utils/query'
export {parseTime, formatAmount, formatPhone, formatPercent, fileSizeLabel} from '@shared/ui-fields'

/**
 * 根据业务值查找字典标签。
 *
 * @param options - 包含业务值和展示标签的选项
 * @param value - 要回显的业务值
 * @returns 对应标签，未匹配时保留值文本，空值返回空字符串
 */
export function selectDictLabel(options: {label?: string, value?: string}[], value: unknown): string {
    if (value == null) return ''
    return options.find((item: { label?: string; value?: string }): boolean => item.value === String(value))?.label ?? String(value)
}

/**
 * 按占位符顺序替换字符串。
 *
 * @param str - 含 %s 的模板
 * @param args - 替换值，当前实现从第二项开始读取
 * @returns 替换后的文本，可用参数不足时为空字符串
 */
export function sprintf(str: string, ...args: string[]): string {
    let flag: boolean = true, i: number = 1
    str = str.replace(/%s/g, function (): string {
        const arg: string = args[i++]
        if (typeof arg === 'undefined') {
            flag = false
            return ''
        }
        return arg
    })
    return flag ? str : ''
}

/**
 * 将新属性递归合并到已有对象。
 *
 * @param source - 接收写入的对象
 * @param target - 需要覆盖或追加的属性
 * @returns 合并后的原对象
 */
export function mergeRecursive(source: Record<string, unknown>, target: Record<string, unknown>): Record<string, unknown> {
    for (const p in target) {
        try {
            if ((target[p] as object).constructor == Object) {
                source[p] = mergeRecursive(source[p] as Record<string, unknown>, target[p] as Record<string, unknown>)
            } else {
                source[p] = target[p]
            }
        } catch (e: unknown) {
            source[p] = target[p]
        }
    }
    return source
}

/**
 * 按字符串标识把部门或菜单列表转为树，父节点不可见或指向自身时作为根展示。
 *
 * @param data - 平铺记录
 * @param key - 记录主键字段名
 * @returns 包含独立子节点数组的根节点列表
 */
export function handleTree<T extends {parentId?: string, children?: T[]}>(data: T[], key: keyof T): T[] {
    type Node = T & {children: T[]}
    const items: Node[] = data.map((row: T): Node => ({...row, children: [] as T[]}))
    const index: Map<string, Node> = new Map<string, Node>(items.map((row: Node): [string, Node] => [String(row[key]), row]))
    const roots: T[] = []
    for (const item of items) {
        const parent: "" | Node | undefined = item.parentId && index.get(item.parentId)
        if (parent && parent !== item) parent.children.push(item)
        else roots.push(item)
    }
    return roots
}

/**
 * 规范路由中的首个重复斜杠并移除末尾斜杠。
 *
 * @param p - 待处理路径
 * @returns 处理后的路由地址
 */
export function getNormalPath(p: string): string {
    if (p.length === 0 || !p || p == 'undefined') {
        return p
    }
    let res: string = p.replace('//', '/')
    if (res[res.length - 1] === '/') {
        return res.slice(0, res.length - 1)
    }
    return res
}

/**
 * 根据响应类型区分文件与下载失败时的 JSON 回执。
 *
 * @param data - 下载接口返回的 Blob
 * @returns 内容类型不是 application/json 时为 true
 */
export function blobValidate(data: Blob): boolean {
    return data.type.split(';')[0].trim().toLowerCase() !== 'application/json'
}


/** PC 表格共享的查询状态、已应用关键字和加载方法。 */
interface TableQuery {
    /** 最近一次请求是否仍在进行 */
    loading: Ref<boolean>
    /** 最近一次请求的失败分类，正常时为 undefined */
    failure: Ref<QueryFailure | undefined>
    /** 最近一次成功查询所用的筛选值，供结果高亮使用 */
    keywords: ShallowRef<Record<string, unknown>>
    /**
     * 加载表格，仅在当前请求成功后更新高亮关键词。
     *
     * @param params - 本次应用的查询参数
     * @param fetchRows - 发起列表查询的函数
     * @param render - 将成功结果写入表格的回调
     * @param clear - 查询失败时清空数据的回调
     * @returns 本轮查询的结果或失败原因已处理
     */
    loadTable: <T>(params: object, fetchRows: () => Promise<T>, render: (result: T) => void, clear: () => void) => Promise<void>
    /** 关闭查询弹窗时作废在途响应并清除加载状态。 */
    cancelQuery: () => void
}

/**
 * 创建独立的 PC 表格查询状态。
 *
 * @returns 加载状态、失败原因、高亮关键字和表格查询方法
 */
export function useTableQuery(): TableQuery {
    const loading: Ref<boolean> = ref<boolean>(false)
    const failure: Ref<QueryFailure | undefined> = ref<QueryFailure>()
    const keywords: ShallowRef<Record<string, unknown>> = shallowRef<Record<string, unknown>>({})
    const query: SharedQuery = useSharedQuery({loading, failure})

    // 仅将最新成功查询对应的筛选值应用于结果高亮。
    function loadTable<T>(params: object, fetchRows: () => Promise<T>, render: (result: T) => void, clear: () => void): Promise<void> {
        const applied: Record<string, unknown> = {...params}
        for (const [key, value] of Object.entries(applied)) {
            if (/^filter[A-Z]/.test(key)) applied[key.charAt(6).toLowerCase() + key.slice(7)] = value
        }
        return query.load<T>(fetchRows, (result: T): void => {
            render(result)
            keywords.value = applied
        }, clear)
    }

    return {loading, failure, keywords, loadTable, cancelQuery: query.cancel}
}
