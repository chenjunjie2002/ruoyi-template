import type {SetupStoreDefinition} from 'pinia'
import type {R} from '@/types'
import type {Ref, ShallowRef, ShallowReactive} from 'vue'
import {getDicts} from '@/api/system/dict/data'
import {optionselect} from '@/api/system/dict/type'
import {queryFailure} from '@/utils/ruoyi'
import type {SysDictType} from '@/types/api/system/dict'
import {createDictStore, type DictStore} from '@shared/stores/dict'
import type {DictItem} from '@shared/types/system/dict'

export interface DictOption {
    label?: string
    value?: string
    elTagType?: string
    elTagClass?: string
}

function formatOption({dictLabel, dictValue, listClass, cssClass}: DictItem): DictOption {
    return {label: dictLabel, value: dictValue, elTagType: listClass, elTagClass: cssClass}
}

type DictSetup = DictStore<DictOption> & {
    typeOptions: ShallowRef<SysDictType[] | undefined>
    typesLoading: Ref<boolean>
    typesFailure: Ref<ReturnType<typeof queryFailure> | undefined>
    loadTypes(refresh?: boolean): Promise<void>
}

const useDictStore: SetupStoreDefinition<'dict', DictSetup> = defineStore<'dict', DictSetup>('dict', (): DictSetup => {
    const dict: ShallowReactive<Map<string, DictOption[]>> = shallowReactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    const store: DictStore<DictOption> = createDictStore<DictOption>(dict, getDicts, formatOption, {throwOnError: false})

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
        return store.refreshAll()
    }

    function cleanDict(): void {
        pendingOptions = undefined
        typeOptions.value = undefined
        typesLoading.value = false
        typesFailure.value = undefined
        store.cleanDict()
    }

    return {...store, cleanDict, refreshAll, typeOptions, typesLoading, typesFailure, loadTypes}
})

export default useDictStore
