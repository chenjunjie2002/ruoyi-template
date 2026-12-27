import {defineStore, type SetupStoreDefinition} from 'pinia'
import {reactive} from 'vue'
import {createDictStore, textOption, type DictStore, type TextOption} from '@shared/stores/dict'
import {getDicts} from '@/api/system/dict/data'

/** 当前端选择器使用的字典选项。 */
export type DictOption = TextOption

/** 移动端字典项的缓存和查询方法。 */
type DictSetup = DictStore<DictOption>

/** 按字典类型缓存选项并管理待完成的字典查询。 */
const useDictStore: SetupStoreDefinition<'dict', DictSetup> = defineStore<'dict', DictSetup>('dict', (): DictSetup => {
    const dict: Map<string, DictOption[]> = reactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    return createDictStore<DictOption>(dict, getDicts, textOption, {throwOnError: true})
})

export default useDictStore
