import type {DictStore} from '../stores/dict'

/** 读取指定类型字典时依赖的缓存和加载方法。 */
type DictSource<T> = Pick<DictStore<T>, 'dict' | 'load'>
/** 将字典缓存的读取函数包装为端内响应式视图的工厂。 */
type DictView<T, V> = (read: () => T[]) => V

/**
 * 并行读取多个字典的选项。
 *
 * @param store - 运行端提供的字典缓存
 * @param types - 所需的类型标识列表
 * @returns 按类型索引的选项快照
 */
export function useDict<T>(store: DictSource<T>, types: string[]): Promise<Record<string, T[]>>
/**
 * 请求字典项并立即创建响应式视图。
 *
 * @param store - 运行端提供的字典缓存
 * @param types - 所需的类型标识列表
 * @param computed - 将选项读取函数包装为计算属性的工厂
 * @returns 按类型索引的响应式选项
 */
export function useDict<T, V>(store: DictSource<T>, types: string[], computed: DictView<T, V>): Record<string, V>
/**
 * 批量加载字典，按当前端的读取方式提供快照或响应式视图。
 *
 * @param store - 运行端提供的字典缓存
 * @param types - 所需的类型标识列表
 * @param computed - 可选的计算属性工厂
 * @returns 传入计算属性工厂时立即返回视图，否则等待全部选项完成后返回快照
 */
export function useDict<T, V>(
    store: DictSource<T>, types: string[], computed?: DictView<T, V>
): Record<string, V> | Promise<Record<string, T[]>> {
    const loading: Promise<void>[] = types.map((type: string): Promise<void> => store.load(type))
    if (computed) {
        const views: Record<string, V> = {}
        types.forEach((type: string): void => {
            views[type] = computed((): T[] => store.dict.get(type) ?? [])
        })
        return views
    }
    return Promise.all(loading).then((): Record<string, T[]> => {
        const options: Record<string, T[]> = {}
        types.forEach((type: string): void => {
            options[type] = store.dict.get(type) ?? []
        })
        return options
    })
}
