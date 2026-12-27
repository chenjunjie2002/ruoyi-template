import request, {requestPage, type R, type PageRes} from '@/utils/request'
import type {PageQuery, WorkEdit, WorkForm, WorkRow} from '../work'

export function listType(data: PageQuery): Promise<PageRes<WorkRow>> {
    return requestPage<WorkRow>('/system/dict/type/list', data)
}

export function getType(dictId: string): Promise<R<WorkRow>> {
    return request<WorkRow>({url: '/system/dict/type/detail', data: {dictId}})
}

export function addType(data: WorkForm): Promise<R<void>> {
    return request<void>({url: '/system/dict/type/add', data})
}

export function updateType(data: WorkEdit): Promise<R<void>> {
    return request<void>({url: '/system/dict/type/edit', data})
}

export function delType(dictId: string): Promise<R<void>> {
    return request<void>({url: '/system/dict/type/remove', data: {dictIds: [dictId]}})
}

export function refreshCache(): Promise<R<void>> {
    return request<void>({url: '/system/dict/type/refreshCache'})
}

export function optionselect(): Promise<R<WorkRow[]>> {
    return request<WorkRow[]>({url: '/system/dict/type/optionselect'})
}
