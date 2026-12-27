import useDictStore, {type DictOption} from '@/store/modules/dict'
import {useDict as readDict} from '@shared/hooks/useDict'
import type {ComputedRef} from 'vue'

export function useDict<T extends string>(...types: T[]): Record<T, ComputedRef<DictOption[]>> {
    return readDict<DictOption, ComputedRef<DictOption[]>>(useDictStore(), types, computed)
}
