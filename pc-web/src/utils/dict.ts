import useDictStore, {type DictOption} from '@/store/modules/dict'
import type {ComputedRef} from 'vue'

export function useDict<T extends string>(...types: T[]): Record<T, ComputedRef<DictOption[]>> {
    const store: ReturnType<typeof useDictStore> = useDictStore()
    const result: Record<T, ComputedRef<DictOption[]>> = {} as Record<T, ComputedRef<DictOption[]>>
    for (const type of types) {
        void store.load(type)
        result[type] = computed((): DictOption[] => store.dict.get(type) ?? [])
    }
    return result
}
