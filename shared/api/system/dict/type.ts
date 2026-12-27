import type {HttpClient} from '../../client'
import type {R, PageRes, DictTypeQueryParams, SysDictType} from '../../../types'

export interface DictTypeApi {
    listType(filters: DictTypeQueryParams): Promise<PageRes<SysDictType>>
    getType(dictId: string): Promise<R<SysDictType>>
    addType(data: SysDictType): Promise<R<void>>
    updateType(data: SysDictType): Promise<R<void>>
    delType(dictId: string | string[]): Promise<R<void>>
    refreshCache(): Promise<R<void>>
    optionselect(): Promise<R<SysDictType[]>>
}

export function createDictTypeApi(http: HttpClient): DictTypeApi {
    return {
        // 查询字典类型列表
        listType(filters: DictTypeQueryParams): Promise<PageRes<SysDictType>> {
            return http.query<PageRes<SysDictType>>('/system/dict/type/list', filters)
        },

        // 查询字典类型详细
        getType(dictId: string): Promise<R<SysDictType>> {
            return http.query<R<SysDictType>>('/system/dict/type/detail', {dictId})
        },

        // 新增字典类型
        addType(data: SysDictType): Promise<R<void>> {
            const {dictName, dictType, status, remark}: typeof data = data
            return http.post<R<void>>('/system/dict/type/add', {dictName, dictType, status, remark})
        },

        // 修改字典类型
        updateType(data: SysDictType): Promise<R<void>> {
            const {version, dictId, dictName, dictType, status, remark}: typeof data = data
            return http.post<R<void>>('/system/dict/type/edit', {version, dictId, dictName, dictType, status, remark})
        },

        // 删除字典类型
        delType(dictId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/dict/type/remove', {dictIds: Array.isArray(dictId) ? dictId : [dictId]})
        },

        // 刷新字典缓存
        refreshCache(): Promise<R<void>> {
            return http.post<R<void>>('/system/dict/type/refreshCache')
        },

        // 获取字典选择框列表
        optionselect(): Promise<R<SysDictType[]>> {
            return http.query<R<SysDictType[]>>('/system/dict/type/optionselect')
        }
    }
}
