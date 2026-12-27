import type {HttpClient} from '../../client'
import type {R, PageRes, DictDataQueryParams, SysDictData, DictItem} from '../../../types'

export interface DictDataApi {
    listData(filters: DictDataQueryParams): Promise<PageRes<SysDictData>>
    getData(dictCode: string): Promise<R<SysDictData>>
    getDicts(dictType: string): Promise<R<DictItem[]>>
    addData(data: SysDictData): Promise<R<void>>
    updateData(data: SysDictData): Promise<R<void>>
    delData(dictCode: string | string[]): Promise<R<void>>
}

export function createDictDataApi(http: HttpClient): DictDataApi {
    return {
        // 查询字典数据列表
        listData(filters: DictDataQueryParams): Promise<PageRes<SysDictData>> {
            return http.query<PageRes<SysDictData>>('/system/dict/data/list', filters)
        },

        // 查询字典数据详细
        getData(dictCode: string): Promise<R<SysDictData>> {
            return http.query<R<SysDictData>>('/system/dict/data/detail', {dictCode})
        },

        // 根据字典类型查询字典数据信息
        getDicts(dictType: string): Promise<R<DictItem[]>> {
            return http.query<R<DictItem[]>>('/system/dict/data/type', {dictType})
        },

        // 新增字典数据
        addData(data: SysDictData): Promise<R<void>> {
            const {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark}: typeof data = data
            return http.post<R<void>>('/system/dict/data/add', {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark})
        },

        // 修改字典数据
        updateData(data: SysDictData): Promise<R<void>> {
            const {
                version, dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status,
                remark
            }: typeof data = data
            return http.post<R<void>>('/system/dict/data/edit', {
                version, dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault,
                status, remark
            })
        },

        // 删除字典数据
        delData(dictCode: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/dict/data/remove', {dictCodes: Array.isArray(dictCode) ? dictCode : [dictCode]})
        }
    }
}
