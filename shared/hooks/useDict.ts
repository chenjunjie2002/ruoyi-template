import type {DictStore} from '../stores/dict'

type DictSource<T> = Pick<DictStore<T>, 'dict' | 'load'>
type DictView<T, V> = (read: () => T[]) => V

// PC 传入 computed 后立即返回响应式视图，移动端等待所有选项就绪后读取。
export function useDict<T>(store: DictSource<T>, types: string[]): Promise<Record<string, T[]>>
export function useDict<T, V>(store: DictSource<T>, types: string[], computed: DictView<T, V>): Record<string, V>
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
