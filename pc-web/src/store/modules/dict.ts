import type {SetupStoreDefinition} from 'pinia'
import type {R, SysDictData} from '@/types'
import type {Ref, ShallowRef, ShallowReactive} from 'vue'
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

type DictSetup = {
    dict: Map<string, DictOption[]>
    load(type: string, refresh?: boolean): Promise<void>
    refreshDict(type: string): Promise<void> | undefined
    refreshAll(): Promise<void[]>
    typeOptions: ShallowRef<SysDictType[] | undefined>
    typesLoading: Ref<boolean>
    typesFailure: Ref<ReturnType<typeof queryFailure> | undefined>
    loadTypes(refresh?: boolean): Promise<void>
}

const useDictStore: SetupStoreDefinition<'dict', DictSetup> = defineStore<'dict', DictSetup>('dict', (): DictSetup => {
    const dict: ShallowReactive<Map<string, DictOption[]>> = shallowReactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    const pending: Map<string, Promise<unknown>> = new Map<string, Promise<unknown>>()

    // 多个已打开的页面共享同一份选项。刷新后晚到的旧响应不能覆盖新值。
    async function load(type: string, refresh: boolean = false): Promise<void> {
        if (!type || (!refresh && (dict.has(type) || pending.has(type)))) return
        const request: Promise<R<SysDictData[]>> = getDicts(type)
        pending.set(type, request)
        try {
            const {data}: R<SysDictData[]> = await request
            if (pending.get(type) !== request) return
            dict.set(type, data.map(({dictLabel, dictValue, listClass, cssClass}: SysDictData): DictOption => ({
                label: dictLabel, value: dictValue, elTagType: listClass, elTagClass: cssClass
            })))
        } catch {
            // 统一请求层已提示错误，稍后打开页面允许重试。
            if (pending.get(type) === request) dict.delete(type)
        } finally {
            if (pending.get(type) === request) pending.delete(type)
        }
    }

    function refreshDict(type: string): Promise<void> | undefined {
        if (dict.has(type) || pending.has(type)) return load(type, true)
    }

    // 已缓存的字典数据页也需按字典 ID 更新改名后的编码和选项。
    const typeOptions: ShallowRef<SysDictType[] | undefined> = shallowRef<SysDictType[]>()
    const typesLoading: Ref<boolean> = ref<boolean>(false)
    const typesFailure: Ref<ReturnType<typeof queryFailure> | undefined> = ref<ReturnType<typeof queryFailure>>()
    let pendingOptions: ReturnType<typeof optionselect> | undefined
    async function loadTypes(refresh: boolean = false): Promise<void> {
        if (!refresh && (typeOptions.value || pendingOptions)) return
        const request: Promise<R<SysDictType[]>> = optionselect()
        pendingOptions = request
        typesLoading.value = true
        typesFailure.value = undefined
        try {
            const {data}: R<SysDictType[]> = await request
            if (pendingOptions === request) typeOptions.value = data
        } catch (error: unknown) {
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

    function refreshAll(): Promise<void[]> {
        if (typeOptions.value || pendingOptions) void loadTypes(true)
        const types: Set<string> = new Set<string>([...dict.keys(), ...pending.keys()])
        return Promise.all(Array.from(types, (type: string): Promise<void> => load(type, true)))
    }

    return {dict, load, refreshDict, refreshAll, typeOptions, typesLoading, typesFailure, loadTypes}
})

export default useDictStore
