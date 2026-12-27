import {post, query} from '@/utils/request'
import type {R, LogininforQueryParams, SysLogininfor, PageRes} from '@/types'

// 查询登录日志列表
export function list(filters: LogininforQueryParams): Promise<PageRes<SysLogininfor>> {
    return query<PageRes<SysLogininfor>>('/monitor/logininfor/list', filters)
}

// 删除登录日志
export function delLogininfor(infoId: string | string[]): Promise<R> {
    return post<R>('/monitor/logininfor/remove', {infoIds: Array.isArray(infoId) ? infoId : [infoId]})
}

// 解锁用户登录状态
export function unlockLogininfor(userName: string): Promise<R> {
    return post<R>('/monitor/logininfor/unlock', {userName})
}

// 清空登录日志
export function cleanLogininfor(): Promise<R> {
    return post<R>('/monitor/logininfor/clean')
}
