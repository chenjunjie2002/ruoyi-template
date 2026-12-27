import {createDictDataApi, type DictDataApi} from '@shared/api/system/dict/data'
import {apiClient} from '@/utils/request'

export const {listData, getData, getDicts, addData, updateData, delData}: DictDataApi = createDictDataApi(apiClient())
