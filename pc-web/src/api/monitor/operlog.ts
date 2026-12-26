import {post, query} from '@/utils/request'
import type {R, ChangeLog, ChangeLogQuery, ChangeOptions, OperlogQueryParams, SysOperLog, PageRes} from '@/types'

// 查询操作日志列表
export function list(filters: OperlogQueryParams): Promise<PageRes<SysOperLog>> {
    return query('/monitor/operlog/list', filters)
}

export function getOperlog(operId: string): Promise<R<SysOperLog>> {
    return query('/monitor/operlog/detail', {operId})
}

export function getTrace(traceId: string): Promise<R<SysOperLog[]>> {
    return query('/monitor/operlog/trace', {traceId})
}

// 删除操作日志
export function delOperlog(operId: string | string[]): Promise<R<number>> {
    return post('/monitor/operlog/remove', {operIds: Array.isArray(operId) ? operId : [operId]})
}

// 清空操作日志
export function cleanOperlog(): Promise<R<number>> {
    return post('/monitor/operlog/clean')
}

// 变更日志按事件分页，携带 eventId 时按该事件中有权查看的记录分页。
export function listChanges(params: ChangeLogQuery): Promise<PageRes<ChangeLog>> {
    return query('/monitor/operlog/changes', params)
}

export function changeOptions(): Promise<R<ChangeOptions>> {
    return query('/monitor/operlog/changes/options')
}
