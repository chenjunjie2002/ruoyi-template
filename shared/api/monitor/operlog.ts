import type {HttpClient} from '../client'
import type {
    R,
    PageRes,
    OperlogQueryParams,
    SysOperLog,
    ChangeLogQuery,
    ChangeRow,
    ChangeOptions
} from '../../types'

export interface OperlogApi {
    list(filters: OperlogQueryParams): Promise<PageRes<SysOperLog>>
    getOperlog(operId: string): Promise<R<SysOperLog>>
    delOperlog(operId: string | string[]): Promise<R<number>>
    listChanges(params: ChangeLogQuery): Promise<PageRes<ChangeRow>>
    changeOptions(): Promise<R<ChangeOptions>>
}

export function createOperlogApi(http: HttpClient): OperlogApi {
    return {
        // 查询操作日志列表
        list(filters: OperlogQueryParams): Promise<PageRes<SysOperLog>> {
            return http.query<PageRes<SysOperLog>>('/monitor/operlog/list', filters)
        },

        getOperlog(operId: string): Promise<R<SysOperLog>> {
            return http.query<R<SysOperLog>>('/monitor/operlog/detail', {operId})
        },

        // 删除操作日志
        delOperlog(operId: string | string[]): Promise<R<number>> {
            return http.post<R<number>>('/monitor/operlog/remove', {operIds: Array.isArray(operId) ? operId : [operId]})
        },

        // 变更日志按事件分页，携带 eventId 时按该事件中有权查看的记录分页。
        listChanges(params: ChangeLogQuery): Promise<PageRes<ChangeRow>> {
            return http.query<PageRes<ChangeRow>>('/monitor/operlog/changes', params)
        },

        changeOptions(): Promise<R<ChangeOptions>> {
            return http.query<R<ChangeOptions>>('/monitor/operlog/changes/options')
        }
    }
}
