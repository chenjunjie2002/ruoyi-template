import {post, query} from '@/utils/request'
import type {R, DictDataQueryParams, SysDictData, PageRes} from '@/types'

// 查询字典数据列表
export function listData(filters: DictDataQueryParams): Promise<PageRes<SysDictData>> {
    return query<PageRes<SysDictData>>('/system/dict/data/list', filters)
}

// 查询字典数据详细
export function getData(dictCode: string): Promise<R<SysDictData>> {
    return query<R<SysDictData>>('/system/dict/data/detail', {dictCode})
}

// 根据字典类型查询字典数据信息
export function getDicts(dictType: string): Promise<R<SysDictData[]>> {
    return query<R<SysDictData[]>>('/system/dict/data/type', {dictType})
}

// 新增字典数据
export function addData(data: SysDictData): Promise<R> {
    const {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark}: typeof data = data
    return post<R>('/system/dict/data/add', {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark})
}

// 修改字典数据
export function updateData(data: SysDictData): Promise<R> {
    const {
        version, dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status,
        remark
    }: typeof data = data
    return post<R>('/system/dict/data/edit', {
        version, dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault,
        status, remark
    })
}

// 删除字典数据
export function delData(dictCode: string | string[]): Promise<R> {
    return post<R>('/system/dict/data/remove', {dictCodes: Array.isArray(dictCode) ? dictCode : [dictCode]})
}
