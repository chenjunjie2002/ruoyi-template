import request, {requestPage} from '@/utils/request'
import type {PageQuery, WorkEdit, WorkForm, WorkRow} from '../work'

export function listData(data: PageQuery) {
    return requestPage<WorkRow>('/system/dict/data/list', data)
}

export function getData(dictCode: string) {
    return request<WorkRow>({url: '/system/dict/data/detail', data: {dictCode}})
}

export function addData(data: WorkForm) {
    return request({url: '/system/dict/data/add', data})
}

export function updateData(data: WorkEdit) {
    return request({url: '/system/dict/data/edit', data})
}

export function delData(dictCode: string) {
    return request({url: '/system/dict/data/remove', data: {dictCodes: [dictCode]}})
}

export function getDicts(dictType: string) {
    return request<{ dictLabel: string; dictValue: string; listClass: string; cssClass: string }[]>({
        url: '/system/dict/data/type',
        data: {dictType}
    })
}
