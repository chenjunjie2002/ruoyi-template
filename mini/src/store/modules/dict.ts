import {defineStore, type SetupStoreDefinition} from 'pinia'
import {reactive} from 'vue'
import {createDictStore, type DictStore} from '@shared/stores/dict'
import type {DictItem} from '@shared/types/system/dict'
import {getDicts} from '@/api/system/dict/data'

export interface DictOption {
    text: string
    value: string
    elTagType?: string
    elTagClass?: string
}

function formatOption({dictLabel, dictValue, listClass, cssClass}: DictItem): DictOption {
    return {text: dictLabel, value: dictValue, elTagType: listClass, elTagClass: cssClass}
}

type DictSetup = DictStore<DictOption>

const useDictStore: SetupStoreDefinition<'dict', DictSetup> = defineStore<'dict', DictSetup>('dict', (): DictSetup => {
    const dict: Map<string, DictOption[]> = reactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    return createDictStore<DictOption>(dict, getDicts, formatOption, {throwOnError: true})
})

export default useDictStore
