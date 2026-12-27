import useDictStore, {type DictOption} from '@/store/modules/dict'
import {useDict as readDict} from '@shared/hooks/useDict'
import type {ComputedRef} from 'vue'

/**
 * 按类型加载并跟踪 PC 字典选项。
 *
 * @param types - 一个或多个字典类型标识
 * @returns 按类型标识索引的计算属性，缓存更新后自动刷新
 */
export function useDict<T extends string>(...types: T[]): Record<T, ComputedRef<DictOption[]>> {
    return readDict<DictOption, ComputedRef<DictOption[]>>(useDictStore(), types, computed)
}
