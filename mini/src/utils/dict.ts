import type {R} from '@/utils/request'
import useDictStore, {type DictOption} from '@/store/modules/dict'
import {getDicts, type DictItem} from '@/api/system/dict/data'

// 列表标签和表单选项共享同一份字典，加载失败由当前页面统一重试。
export async function useDict(...types: string[]): Promise<Record<string, DictOption[]>> {
    const store: ReturnType<typeof useDictStore> = useDictStore()
    const result: Record<string, DictOption[]> = {}
    await Promise.all(types.map(async (type: string): Promise<void> => {
        let options: DictOption[] | undefined = store.getDict(type)
        if (!options) {
            const {data}: R<DictItem[]> = await getDicts(type)
            options = data.map((item: DictItem): DictOption => ({
                text: item.dictLabel, value: item.dictValue, elTagType: item.listClass, elTagClass: item.cssClass
            }))
            store.setDict(type, options)
        }
        result[type] = options
    }))
    return result
}
