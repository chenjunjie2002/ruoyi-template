import {createDictDataApi, type DictDataApi} from '@shared/api/system/dict/data'
import {apiClient} from '@/utils/request'
export type {DictItem} from '@shared/types/system/dict'

export const {
    listData, getData, addData, updateData, delData, getDicts
}: DictDataApi = createDictDataApi(apiClient())
