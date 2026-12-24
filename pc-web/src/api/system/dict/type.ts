import request from '@/utils/request'
import type {R, DictTypeQueryParams, SysDictType, TableDataInfo} from '@/types'

// 查询字典类型列表
export function listType(query: DictTypeQueryParams): Promise<TableDataInfo<SysDictType>> {
    return request({
        url: '/system/dict/type/list',
        method: 'get',
        params: query
    })
}

// 查询字典类型详细
export function getType(dictId: string): Promise<R<SysDictType>> {
    return request({
        url: '/system/dict/type/' + dictId,
        method: 'get'
    })
}

// 新增字典类型
export function addType(data: SysDictType): Promise<R> {
    const {dictName, dictType, status, remark} = data
    return request({
        url: '/system/dict/type',
        method: 'post',
        data: {dictName, dictType, status, remark}
    })
}

// 修改字典类型
export function updateType(data: SysDictType): Promise<R> {
    const {dictId, dictName, dictType, status, remark} = data
    return request({
        url: '/system/dict/type',
        method: 'put',
        data: {dictId, dictName, dictType, status, remark}
    })
}

// 删除字典类型
export function delType(dictId: string | string[]): Promise<R> {
    return request({
        url: '/system/dict/type/' + dictId,
        method: 'delete'
    })
}

// 刷新字典缓存
export function refreshCache(): Promise<R> {
    return request({
        url: '/system/dict/type/refreshCache',
        method: 'delete'
    })
}

// 获取字典选择框列表
export function optionselect(): Promise<R<SysDictType[]>> {
    return request({
        url: '/system/dict/type/optionselect',
        method: 'get'
    })
}
