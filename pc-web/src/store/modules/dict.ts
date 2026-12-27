import type {SetupStoreDefinition} from 'pinia'
import type {R} from '@/types'
import type {Ref, ShallowRef, ShallowReactive} from 'vue'
import {getDicts} from '@/api/system/dict/data'
import {optionselect} from '@/api/system/dict/type'
import {queryFailure} from '@/utils/ruoyi'
import type {SysDictType} from '@/types/api/system/dict'
import {createDictStore, labelOption, type DictStore, type LabelOption} from '@shared/stores/dict'

/** 当前端选择器使用的字典选项。 */
export type DictOption = Partial<LabelOption>

/** PC 字典状态，除字典项外还缓存字典类型选择列表。 */
type DictSetup = DictStore<DictOption> & {
    /** 字典类型列表，尚未加载或加载失败时为 undefined */
    typeOptions: ShallowRef<SysDictType[] | undefined>
    /** 是否正在读取字典类型 */
    typesLoading: Ref<boolean>
    /** 最近一次字典类型查询的失败原因 */
    typesFailure: Ref<ReturnType<typeof queryFailure> | undefined>
    /**
     * 获取可选择的字典类型列表，仅当前请求可写回选项。
     *
     * @param refresh - 是否强制重新查询
     * @returns 成功时更新选项，失败时记录分类
     */
    loadTypes(refresh?: boolean): Promise<void>
}

/** 按字典类型缓存选项并管理待完成的字典查询。 */
const useDictStore: SetupStoreDefinition<'dict', DictSetup> = defineStore<'dict', DictSetup>('dict', (): DictSetup => {
    const dict: ShallowReactive<Map<string, DictOption[]>> = shallowReactive<Map<string, DictOption[]>>(new Map<string, DictOption[]>())
    const store: DictStore<DictOption> = createDictStore<DictOption>(dict, getDicts, labelOption, {throwOnError: false})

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
