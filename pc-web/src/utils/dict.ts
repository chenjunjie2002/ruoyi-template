import useDictStore, {type DictOption} from '@/store/modules/dict'
import type {ComputedRef} from 'vue'

export function useDict<T extends string>(...types: T[]) {
    const store = useDictStore()
    const result = {} as Record<T, ComputedRef<DictOption[]>>
    for (const type of types) {
        void store.load(type)
        result[type] = computed(() => store.dict.get(type) ?? [])
    }
    return result
}
