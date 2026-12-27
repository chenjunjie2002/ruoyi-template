import {defineStore, type SetupStoreDefinition} from 'pinia'
import {reactive} from 'vue'
import {createDictStore, type DictStore} from '@shared/stores/dict'
import type {DictItem} from '@shared/types/system/dict'
import {getDicts} from '@/api/system/dict/data'

/** 移动端字典选项及标签样式。 */
export interface DictOption {
    /** 字典标签 */
    text: string
    /** 随业务表单提交的字典值 */
    value: string
    /** 标签的展示类型 */
    elTagType?: string
    /** 标签的自定义样式类 */
    elTagClass?: string
}

/**
 * 将字典接口记录转换为当前端选项。
 *
 * @param options - 服务端提供的字典项
 * @returns 保留字典值、标签和样式的选项
 */
function formatOption({dictLabel, dictValue, listClass, cssClass}: DictItem): DictOption {
    return {text: dictLabel, value: dictValue, elTagType: listClass, elTagClass: cssClass}
}

/** 移动端字典项的缓存和查询方法。 */
type DictSetup = DictStore<DictOption>

/** 按字典类型缓存选项并管理待完成的字典查询。 */
const useDictStore: SetupStoreDefinition<'dict', DictSetup> = defineStore<'dict', DictSetup>('dict', (): DictSetup => {
    const dict: Map<string, DictOption[]> = reactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    return createDictStore<DictOption>(dict, getDicts, formatOption, {throwOnError: true})
})

export default useDictStore
