import useDictStore, {type DictOption} from '@/store/modules/dict'
import {useDict as readDict} from '@shared/hooks/useDict'

/**
 * 等待所有指定类型的字典选项加载完成。
 *
 * @param types - 一个或多个字典类型标识
 * @returns 按类型标识索引的字典选项，查询失败时由调用方处理
 */
export function useDict(...types: string[]): Promise<Record<string, DictOption[]>> {
    return readDict<DictOption>(useDictStore(), types)
}
