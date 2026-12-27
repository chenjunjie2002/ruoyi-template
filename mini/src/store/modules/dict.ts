import {defineStore, type SetupStoreDefinition} from 'pinia'
import {reactive} from 'vue'

export interface DictOption {
    text: string
    value: string
    elTagType?: string
    elTagClass?: string
}

interface DictStore {
    dict: Map<string, DictOption[]>
    getDict(key: string): DictOption[] | undefined
    setDict(key: string, value: DictOption[]): Map<string, DictOption[]>
    removeDict(key: string): boolean
    cleanDict(): void
}

const useDictStore: SetupStoreDefinition<'dict', DictStore> = defineStore<'dict', DictStore>('dict', (): DictStore => {
    const dict: Map<string, DictOption[]> = reactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    const getDict: DictStore['getDict'] = (key: string): DictOption[] | undefined => dict.get(key)
    const setDict: DictStore['setDict'] = (key: string, value: DictOption[]): Map<string, DictOption[]> => dict.set(key, value)
    const removeDict: DictStore['removeDict'] = (key: string): boolean => dict.delete(key)
    const cleanDict: DictStore['cleanDict'] = (): void => dict.clear()
    return {dict, getDict, setDict, removeDict, cleanDict}
})

export default useDictStore
