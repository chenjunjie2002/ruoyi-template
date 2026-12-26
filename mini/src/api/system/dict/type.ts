import request, {requestPage} from '@/utils/request'
import type {PageQuery, WorkEdit, WorkForm, WorkRow} from '../work'

export function listType(data: PageQuery) {
    return requestPage<WorkRow>('/system/dict/type/list', data)
}

export function getType(dictId: string) {
    return request<WorkRow>({url: '/system/dict/type/detail', data: {dictId}})
}

export function addType(data: WorkForm) {
    return request({url: '/system/dict/type/add', data})
}

export function updateType(data: WorkEdit) {
    return request({url: '/system/dict/type/edit', data})
}

export function delType(dictId: string) {
    return request({url: '/system/dict/type/remove', data: {dictIds: [dictId]}})
}

export function refreshCache() {
    return request({url: '/system/dict/type/refreshCache'})
}

export function optionselect() {
    return request<WorkRow[]>({url: '/system/dict/type/optionselect'})
}
