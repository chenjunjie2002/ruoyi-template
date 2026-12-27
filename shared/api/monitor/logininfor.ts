import type {HttpClient} from '../client'
import type {R, PageRes, LogininforQueryParams, SysLogininfor} from '../../types'

export interface LogininforApi {
    list(filters: LogininforQueryParams): Promise<PageRes<SysLogininfor>>
    delLogininfor(infoId: string | string[]): Promise<R<void>>
}

export function createLogininforApi(http: HttpClient): LogininforApi {
    return {
        // 查询登录日志列表
        list(filters: LogininforQueryParams): Promise<PageRes<SysLogininfor>> {
            return http.query<PageRes<SysLogininfor>>('/monitor/logininfor/list', filters)
        },

        // 删除登录日志
        delLogininfor(infoId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/monitor/logininfor/remove', {infoIds: Array.isArray(infoId) ? infoId : [infoId]})
        }
    }
}
