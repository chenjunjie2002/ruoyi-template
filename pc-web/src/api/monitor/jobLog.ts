import request from '@/utils/request'
import type {R, JobLogQueryParams, SysJobLog, TableDataInfo} from '@/types'

// 查询调度日志列表
export function listJobLog(query: JobLogQueryParams): Promise<TableDataInfo<SysJobLog>> {
    return request({
        url: '/monitor/jobLog/list',
        method: 'get',
        params: query
    })
}

// 删除调度日志
export function delJobLog(jobLogId: number | number[]): Promise<R> {
    return request({
        url: '/monitor/jobLog/' + jobLogId,
        method: 'delete'
    })
}

// 清空调度日志
export function cleanJobLog(): Promise<R> {
    return request({
        url: '/monitor/jobLog/clean',
        method: 'delete'
    })
}

