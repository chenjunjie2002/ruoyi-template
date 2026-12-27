import request, {requestPage, type R, type PageRes} from '@/utils/request'
import type {PageQuery, WorkEdit, WorkForm, WorkRow} from '../work'

export function listData(data: PageQuery): Promise<PageRes<WorkRow>> {
    return requestPage<WorkRow>('/system/dict/data/list', data)
}

export function getData(dictCode: string): Promise<R<WorkRow>> {
    return request<WorkRow>({url: '/system/dict/data/detail', data: {dictCode}})
}

export function addData(data: WorkForm): Promise<R<void>> {
    return request<void>({url: '/system/dict/data/add', data})
}

export function updateData(data: WorkEdit): Promise<R<void>> {
    return request<void>({url: '/system/dict/data/edit', data})
}

export function delData(dictCode: string): Promise<R<void>> {
    return request<void>({url: '/system/dict/data/remove', data: {dictCodes: [dictCode]}})
}

export interface DictItem {
    dictLabel: string
    dictValue: string
    listClass: string
    cssClass: string
}

export function getDicts(dictType: string): Promise<R<DictItem[]>> {
    return request<DictItem[]>({
        url: '/system/dict/data/type',
        data: {dictType}
    })
}
