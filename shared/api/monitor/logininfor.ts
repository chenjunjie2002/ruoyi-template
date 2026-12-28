import type {HttpClient} from '../client'
import type {R, PageRes, LogininforQueryParams, SysLogininfor} from '../../types'

/** 登录日志的跨端调用接口。 */
export interface LogininforApi {
    /**
     * 分页查询登录日志。 `POST /monitor/logininfor/list`
     * 按账号、登录地址、状态和时间等条件筛选，可按账号或登录时间排序。
     *
     * @param filters - 登录记录筛选条件、排序方式和分页参数
     * @returns 登录记录及分页信息
     */
    list(filters: LogininforQueryParams): Promise<PageRes<SysLogininfor>>
    /**
     * 删除指定登录日志。 `POST /monitor/logininfor/remove`
     * 只删除所选编号对应的登录记录。
     *
     * @param infoId - 单个登录日志编号或编号列表
     * @returns 登录日志删除结果，data 为空
     */
    delLogininfor(infoId: string | string[]): Promise<R<void>>
    /**
     * 解除账号登录锁定。 `POST /monitor/logininfor/unlock`
     * 清除该账号的密码错误计数，允许重新尝试登录。
     *
     * @param userName - 需要解锁的用户账号
     * @returns 登录锁定解除结果，data 为空
     */
    unlockLogininfor(userName: string): Promise<R<void>>
    /**
     * 清空登录日志。 `POST /monitor/logininfor/clean`
     * 清除全部登录记录，不受当前列表筛选条件限制。
     *
     * @returns 登录日志清空结果，data 为空
     */
    cleanLogininfor(): Promise<R<void>>
}

/**
 * 将登录日志接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的登录日志接口
 */
export function createLogininforApi(http: HttpClient): LogininforApi {
    return {
        // 查询登录日志列表
        list(filters: LogininforQueryParams): Promise<PageRes<SysLogininfor>> {
            return http.query<PageRes<SysLogininfor>>('/monitor/logininfor/list', filters)
        },

        // 删除登录日志
        delLogininfor(infoId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/monitor/logininfor/remove', {infoIds: Array.isArray(infoId) ? infoId : [infoId]})
        },

        unlockLogininfor(userName: string): Promise<R<void>> {
            return http.post<R<void>>('/monitor/logininfor/unlock', {userName})
        },

        cleanLogininfor(): Promise<R<void>> {
            return http.post<R<void>>('/monitor/logininfor/clean')
        }
    }
}
