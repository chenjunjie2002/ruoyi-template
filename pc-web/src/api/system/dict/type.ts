import {post, query} from '@/utils/request'
import type {DictTypeQueryParams, PageRes, R, SysDictType} from '@/types'

// 查询字典类型列表
export function listType(filters: DictTypeQueryParams): Promise<PageRes<SysDictType>> {
    return query('/system/dict/type/list', filters)
}

// 查询字典类型详细
export function getType(dictId: string): Promise<R<SysDictType>> {
    return query('/system/dict/type/detail', {dictId})
}

// 新增字典类型
export function addType(data: SysDictType): Promise<R> {
    const {dictName, dictType, status, remark} = data
    return post('/system/dict/type/add', {dictName, dictType, status, remark})
}

// 修改字典类型
export function updateType(data: SysDictType): Promise<R> {
    const {version, dictId, dictName, dictType, status, remark} = data
    return post('/system/dict/type/edit', {version, dictId, dictName, dictType, status, remark})
}

// 删除字典类型
export function delType(dictId: string | string[]): Promise<R> {
    return post('/system/dict/type/remove', {dictIds: Array.isArray(dictId) ? dictId : [dictId]})
}

// 刷新字典缓存
export function refreshCache(): Promise<R> {
    return post('/system/dict/type/refreshCache')
}

// 获取字典选择框列表
export function optionselect(): Promise<R<SysDictType[]>> {
    return query('/system/dict/type/optionselect')
}
