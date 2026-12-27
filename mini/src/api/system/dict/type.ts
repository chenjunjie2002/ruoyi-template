import {createDictTypeApi, type DictTypeApi} from '@shared/api/system/dict/type'
import {apiClient} from '@/utils/request'

export const {
    listType, getType, addType, updateType, delType, refreshCache, optionselect
}: DictTypeApi = createDictTypeApi(apiClient())
