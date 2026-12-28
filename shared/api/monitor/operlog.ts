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

/** 操作日志和变更审计的跨端调用接口。 */
export interface OperlogApi {
    /**
     * 分页查询操作日志。 `POST /monitor/operlog/list`
     * 支持按调用链、日志来源、业务类型、执行状态和耗时等条件筛选。
     *
     * @param filters - 操作筛选条件、排序方式和分页参数
     * @returns 操作日志摘要及分页信息
     */
    list(filters: OperlogQueryParams): Promise<PageRes<SysOperLog>>
    /**
     * 获取操作日志详情。 `POST /monitor/operlog/detail`
     * 按操作编号读取该次调用的请求、响应和异常信息。
     *
     * @param operId - 操作编号
     * @returns 操作日志详情
     */
    getOperlog(operId: string): Promise<R<SysOperLog>>
    /**
     * 删除指定操作日志。 `POST /monitor/operlog/remove`
     * 只删除所选记录中 clearable 为 true 的日志。
     *
     * @param operId - 单个操作编号或待删除的操作编号列表
     * @returns data 为实际删除的记录数
     */
    delOperlog(operId: string | string[]): Promise<R<number>>
    /**
     * 分页查询变更记录。 `POST /monitor/operlog/changes`
     * 按业务权限和数据范围过滤，每页最多 100 条。按记录编号查找时还需传对象类型。
     *
     * @param params - 分页及筛选条件，指定 eventId 可展开单次事件下的记录
     * @returns 可见的变更记录及分页信息，敏感字段按权限脱敏
     */
    listChanges(params: ChangeLogQuery): Promise<PageRes<ChangeRow>>
    /**
     * 获取变更查询选项。 `POST /monitor/operlog/changes/options`
     * 根据当前账号的查询权限生成可选的发起功能和业务对象。
     *
     * @returns 发起功能、变更动作、字段和对象类型选项
     */
    changeOptions(): Promise<R<ChangeOptions>>
    /**
     * 查询调用链。 `POST /monitor/operlog/trace`
     * 用 parentOperId 连接父子调用，用 previousOperId 确定先后顺序。
     *
     * @param traceId - 调用链标识
     * @returns 调用链节点列表
     */
    getTrace(traceId: string): Promise<R<SysOperLog[]>>
    /**
     * 清理全部可删除的操作日志。 `POST /monitor/operlog/clean`
     * 清除所有允许清理的记录，保留受保护的日志。
     *
     * @returns data 为实际删除的记录数
     */
    cleanOperlog(): Promise<R<number>>
}

/**
 * 将操作日志和变更审计接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的操作日志和变更审计接口
 */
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
        },

        getTrace(traceId: string): Promise<R<SysOperLog[]>> {
            return http.query<R<SysOperLog[]>>('/monitor/operlog/trace', {traceId})
        },

        cleanOperlog(): Promise<R<number>> {
            return http.post<R<number>>('/monitor/operlog/clean')
        }
    }
}
