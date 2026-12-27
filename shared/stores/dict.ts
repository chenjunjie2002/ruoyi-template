import type {R} from '../types/common'
import type {DictItem} from '../types/system/dict'

export interface DictStore<T> {
    dict: Map<string, T[]>
    getDict(type: string): T[] | undefined
    setDict(type: string, options: T[]): Map<string, T[]>
    removeDict(type: string): boolean
    cleanDict(): void
    load(type: string, refresh?: boolean): Promise<void>
    refreshDict(type: string): Promise<void> | undefined
    refreshAll(): Promise<void[]>
}

// Map 的响应式包装和选项展示字段由各端提供，缓存和在途请求只属于当前 Pinia 实例。
export function createDictStore<T>(
    dict: Map<string, T[]>,
    getDicts: (type: string) => Promise<R<DictItem[]>>,
    format: (item: DictItem) => T,
    {throwOnError}: {throwOnError: boolean}
): DictStore<T> {
    const pending: Map<string, Promise<void>> = new Map<string, Promise<void>>()

    function load(type: string, refresh: boolean = false): Promise<void> {
        if (!type || (!refresh && dict.has(type))) return Promise.resolve()
        const active: Promise<void> | undefined = pending.get(type)
        if (!refresh && active) return active

        // 强制刷新、换号或手动清空后，旧响应不能写回缓存或清除新的请求。
        const request: Promise<void> = getDicts(type).then(({data}: R<DictItem[]>): void => {
            if (pending.get(type) === request) dict.set(type, data.map<T>(format))
        }).catch((error: unknown): void => {
            if (pending.get(type) === request) dict.delete(type)
            // PC 请求层统一提示，移动端由发起加载的页面处理重试。
            if (throwOnError) throw error
        }).finally((): void => {
            if (pending.get(type) === request) pending.delete(type)
        })
        pending.set(type, request)
        return request
    }

    function refreshDict(type: string): Promise<void> | undefined {
        if (dict.has(type) || pending.has(type)) return load(type, true)
    }

    function refreshAll(): Promise<void[]> {
        const types: Set<string> = new Set<string>([...dict.keys(), ...pending.keys()])
        return Promise.all(Array.from(types, (type: string): Promise<void> => load(type, true)))
    }

    function getDict(type: string): T[] | undefined {
        return dict.get(type)
    }

    function setDict(type: string, options: T[]): Map<string, T[]> {
        pending.delete(type)
        return dict.set(type, options)
    }

    function removeDict(type: string): boolean {
        pending.delete(type)
        return dict.delete(type)
    }

    function cleanDict(): void {
        pending.clear()
        dict.clear()
    }

    return {dict, getDict, setDict, removeDict, cleanDict, load, refreshDict, refreshAll}
}
