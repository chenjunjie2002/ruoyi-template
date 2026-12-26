import useDictStore, {type DictOption} from '@/store/modules/dict'
import {getDicts} from '@/api/system/dict/data'

// 列表标签和表单选项共享同一份字典，加载失败由当前页面统一重试。
export async function useDict(...types: string[]) {
    const store = useDictStore()
    const result: Record<string, DictOption[]> = {}
    await Promise.all(types.map(async type => {
        let options = store.getDict(type)
        if (!options) {
            const {data} = await getDicts(type)
            options = data.map(item => ({
                text: item.dictLabel, value: item.dictValue, elTagType: item.listClass, elTagClass: item.cssClass
            }))
            store.setDict(type, options)
        }
        result[type] = options
    }))
    return result
}
