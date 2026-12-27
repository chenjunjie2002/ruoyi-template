import {createOperlogApi, type OperlogApi} from '@shared/api/monitor/operlog'
import {apiClient, query, post} from '@/utils/request'
import type {R, SysOperLog} from '@/types'

export const {list, getOperlog, delOperlog, listChanges, changeOptions}: OperlogApi = createOperlogApi(apiClient())

export function getTrace(traceId: string): Promise<R<SysOperLog[]>> {
    return query<R<SysOperLog[]>>('/monitor/operlog/trace', {traceId})
}

// 清空操作日志
export function cleanOperlog(): Promise<R<number>> {
    return post<R<number>>('/monitor/operlog/clean')
}
