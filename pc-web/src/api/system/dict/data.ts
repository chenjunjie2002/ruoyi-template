import request from '@/utils/request'
import type {R, DictDataQueryParams, SysDictData, TableDataInfo} from '@/types'

// 查询字典数据列表
export function listData(query: DictDataQueryParams): Promise<TableDataInfo<SysDictData>> {
    return request({
        url: '/system/dict/data/list',
        method: 'get',
        params: query
    })
}

// 查询字典数据详细
export function getData(dictCode: string): Promise<R<SysDictData>> {
    return request({
        url: '/system/dict/data/' + dictCode,
        method: 'get'
    })
}

// 根据字典类型查询字典数据信息
export function getDicts(dictType: string): Promise<R<SysDictData[]>> {
    return request({
        url: '/system/dict/data/type/' + dictType,
        method: 'get'
    })
}

// 新增字典数据
export function addData(data: SysDictData): Promise<R> {
    const {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark} = data
    return request({
        url: '/system/dict/data',
        method: 'post',
        data: {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark}
    })
}

// 修改字典数据
export function updateData(data: SysDictData): Promise<R> {
    const {
        dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status,
        remark
    } = data
    return request({
        url: '/system/dict/data',
        method: 'put',
        data: {
            dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status,
            remark
        }
    })
}

// 删除字典数据
export function delData(dictCode: string | string[]): Promise<R> {
    return request({
        url: '/system/dict/data/' + dictCode,
        method: 'delete'
    })
}
