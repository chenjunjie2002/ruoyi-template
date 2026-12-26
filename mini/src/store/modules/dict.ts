import {defineStore} from 'pinia'
import {reactive} from 'vue'

export interface DictOption {
    text: string
    value: string
    elTagType?: string
    elTagClass?: string
}

const useDictStore = defineStore('dict', () => {
    const dict = reactive(new Map<string, DictOption[]>())
    const getDict = (key: string) => dict.get(key)
    const setDict = (key: string, value: DictOption[]) => dict.set(key, value)
    const removeDict = (key: string) => dict.delete(key)
    const cleanDict = () => dict.clear()
    return {dict, getDict, setDict, removeDict, cleanDict}
})

export default useDictStore
