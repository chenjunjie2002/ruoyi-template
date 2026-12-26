import {post, query} from '@/utils/request'
import type {LogininforQueryParams, PageRes, R, SysLogininfor} from '@/types'

// 查询登录日志列表
export function list(filters: LogininforQueryParams): Promise<PageRes<SysLogininfor>> {
    return query('/monitor/logininfor/list', filters)
}

// 删除登录日志
export function delLogininfor(infoId: string | string[]): Promise<R> {
    return post('/monitor/logininfor/remove', {infoIds: Array.isArray(infoId) ? infoId : [infoId]})
}

// 解锁用户登录状态
export function unlockLogininfor(userName: string): Promise<R> {
    return post('/monitor/logininfor/unlock', {userName})
}

// 清空登录日志
export function cleanLogininfor(): Promise<R> {
    return post('/monitor/logininfor/clean')
}
