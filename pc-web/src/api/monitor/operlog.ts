import request from '@/utils/request'
import type {AjaxResult, ChangeLog, ChangeLogQuery, ChangeOptions, OperlogQueryParams, SysOperLog, TableDataInfo} from '@/types'

// 查询操作日志列表
export function list(query: OperlogQueryParams): Promise<TableDataInfo<SysOperLog[]>> {
    return request({
        url: '/monitor/operlog/list',
        method: 'get',
        params: query
    })
}

// 删除操作日志
export function delOperlog(operId: number | number[]): Promise<AjaxResult> {
    return request({
        url: '/monitor/operlog/' + operId,
        method: 'delete'
    })
}

// 清空操作日志
export function cleanOperlog(): Promise<AjaxResult> {
    return request({
        url: '/monitor/operlog/clean',
        method: 'delete'
    })
}

// 变更日志按事件分页，携带 eventId 时按该事件中有权查看的记录分页。
export function listChanges(params: ChangeLogQuery): Promise<TableDataInfo<ChangeLog>> {
    return request({url: '/monitor/operlog/changes', method: 'get', params})
}

export function changeOptions(): Promise<AjaxResult<ChangeOptions>> {
    return request({url: '/monitor/operlog/changes/options', method: 'get'})
}
