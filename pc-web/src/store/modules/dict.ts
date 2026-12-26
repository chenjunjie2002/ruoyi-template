import {getDicts} from '@/api/system/dict/data'
import {optionselect} from '@/api/system/dict/type'
import {queryFailure} from '@/utils/ruoyi'
import type {SysDictType} from '@/types/api/system/dict'

export interface DictOption {
    label?: string
    value?: string
    elTagType?: string
    elTagClass?: string
}

const useDictStore = defineStore('dict', () => {
    const dict = shallowReactive(new Map<string, DictOption[]>())
    const pending = new Map<string, Promise<unknown>>()

    // 多个已打开的页面共享同一份选项。刷新后晚到的旧响应不能覆盖新值。
    async function load(type: string, refresh = false) {
        if (!type || (!refresh && (dict.has(type) || pending.has(type)))) return
        const request = getDicts(type)
        pending.set(type, request)
        try {
            const {data} = await request
            if (pending.get(type) !== request) return
            dict.set(type, data.map(({dictLabel, dictValue, listClass, cssClass}) => ({
                label: dictLabel, value: dictValue, elTagType: listClass, elTagClass: cssClass
            })))
        } catch {
            // 统一请求层已提示错误，稍后打开页面允许重试。
            if (pending.get(type) === request) dict.delete(type)
        } finally {
            if (pending.get(type) === request) pending.delete(type)
        }
    }

    function refreshDict(type: string) {
        if (dict.has(type) || pending.has(type)) return load(type, true)
    }

    // 已缓存的字典数据页也需按字典 ID 更新改名后的编码和选项。
    const typeOptions = shallowRef<SysDictType[]>()
    const typesLoading = ref(false)
    const typesFailure = ref<ReturnType<typeof queryFailure>>()
    let pendingOptions: ReturnType<typeof optionselect> | undefined
    async function loadTypes(refresh = false) {
        if (!refresh && (typeOptions.value || pendingOptions)) return
        const request = optionselect()
        pendingOptions = request
        typesLoading.value = true
        typesFailure.value = undefined
        try {
            const {data} = await request
            if (pendingOptions === request) typeOptions.value = data
        } catch (error) {
            if (pendingOptions !== request) return
            typeOptions.value = undefined
            typesFailure.value = queryFailure(error)
        } finally {
            if (pendingOptions === request) {
                pendingOptions = undefined
                typesLoading.value = false
            }
        }
    }

    function refreshAll() {
        if (typeOptions.value || pendingOptions) void loadTypes(true)
        const types = new Set([...dict.keys(), ...pending.keys()])
        return Promise.all(Array.from(types, type => load(type, true)))
    }

    return {dict, load, refreshDict, refreshAll, typeOptions, typesLoading, typesFailure, loadTypes}
})

export default useDictStore
