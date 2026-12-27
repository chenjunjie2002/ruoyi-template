import {createOperlogApi, type OperlogApi} from '@shared/api/monitor/operlog'
import {apiClient, query, post} from '@/utils/request'
import type {R, SysOperLog} from '@/types'

export const {list, getOperlog, delOperlog, listChanges, changeOptions}: OperlogApi = createOperlogApi(apiClient())

/**
 * 查询调用链。 `POST /monitor/operlog/trace`
 * 用 parentOperId 连接父子调用，用 previousOperId 确定先后顺序。
 *
 * @param traceId - 调用链标识
 * @returns 调用链节点列表
 */
export function getTrace(traceId: string): Promise<R<SysOperLog[]>> {
    return query<R<SysOperLog[]>>('/monitor/operlog/trace', {traceId})
}

/**
 * 清理全部可删除的操作日志。 `POST /monitor/operlog/clean`
 * 清除所有允许清理的记录，保留受保护的日志。
 *
 * @returns data 为实际删除的记录数
 */
export function cleanOperlog(): Promise<R<number>> {
    return post<R<number>>('/monitor/operlog/clean')
}
