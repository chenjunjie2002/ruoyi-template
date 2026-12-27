import type {R} from '../types/common'
import type {DictItem} from '../types/system/dict'

/** 字典列表和标签组件共同使用的值与样式。 */
interface DictOptionStyle {
    /** 保留服务端字符串编码，包括空串和字符串零。 */
    value: string
    /** 字典标签的展示类型。 */
    elTagType?: string
    /** 字典标签的自定义样式类。 */
    elTagClass?: string
}

/** 使用 label 作为展示文本的字典选项。 */
export interface LabelOption extends DictOptionStyle {
    /** 选项显示名称。 */
    label: string
}

/** 使用 text 作为展示文本的字典选项。 */
export interface TextOption extends DictOptionStyle {
    /** 选项显示名称。 */
    text: string
}

/**
 * 将接口记录转换为选择器与标签可直接使用的字典选项。
 *
 * @param item - 服务端返回的单条字典数据
 * @returns 保留原值及样式的 label 选项
 */
export function labelOption(item: DictItem): LabelOption {
    return {label: item.dictLabel, value: item.dictValue, elTagType: item.listClass, elTagClass: item.cssClass}
}

/**
 * 将字典和筛选选项的展示字段改为 text，保留字典编码和样式。
 *
 * @param option - 使用 label 的候选项
 * @returns 适用于筛选器及移动端选择器的选项
 */
export function asTextOption(option: LabelOption): TextOption {
    const {label, ...style}: LabelOption = option
    return {...style, text: label}
}

/**
 * 为读取 text 的选择器转换字典记录，沿用相同的字典值及样式。
 *
 * @param item - 服务端返回的单条字典数据
 * @returns 仅用 text 表示标签的选项
 */
export function textOption(item: DictItem): TextOption {
    return asTextOption(labelOption(item))
}

/** 当前应用实例内按类型管理字典选项缓存与查询的接口。 */
export interface DictStore<T> {
    /** 按类型标识缓存的端内字典选项 */
    dict: Map<string, T[]>
    /**
     * 读取已缓存的字典选项。
     *
     * @param type - 字典类型标识
     * @returns 缓存选项，尚未载入时为 undefined
     */
    getDict(type: string): T[] | undefined
    /**
     * 替换某类字典选项，防止原查询结果覆盖手工设置。
     *
     * @param type - 字典类型标识
     * @param options - 替换后的全部选项
     * @returns 写入后的缓存映射
     */
    setDict(type: string, options: T[]): Map<string, T[]>
    /**
     * 移除某类字典缓存并使此前的请求失效。
     *
     * @param type - 字典类型标识
     * @returns 是否删除了已有缓存
     */
    removeDict(type: string): boolean
    /**
     * 清空当前实例的字典缓存并忽略清空前发出的查询结果。
     */
    cleanDict(): void
    /**
     * 按类型请求字典项，同一类型默认复用缓存或在途请求。
     *
     * @param type - 字典类型标识
     * @param refresh - 是否忽略缓存和在途请求重新加载
     * @returns 加载完成的任务，失败时是否向调用方抛出由端内配置决定
     */
    load(type: string, refresh?: boolean): Promise<void>
    /**
     * 重新读取已加载或查询中的指定字典。
     *
     * @param type - 字典类型标识
     * @returns 刷新任务，未使用过该类型时为 undefined
     */
    refreshDict(type: string): Promise<void> | undefined
    /**
     * 刷新当前已加载及查询中的全部字典。
     *
     * @returns 所有类型的刷新任务完成后的结果
     */
    refreshAll(): Promise<void[]>
}

// Map 的响应式包装和选项展示字段由各端提供，缓存和在途请求只属于当前 Pinia 实例。
/**
 * 在当前应用实例中创建字典缓存，避免过期响应覆盖新数据。
 *
 * @param dict - 按类型存储选项的映射
 * @param getDicts - 按类型请求字典项的接口
 * @param format - 将接口记录转换为当前端选项的函数
 * @param options - throwOnError 决定是否将加载错误传给调用者
 * @returns 字典选项的查询、写入、刷新及清理方法
 */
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
