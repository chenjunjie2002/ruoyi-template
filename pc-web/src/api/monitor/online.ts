import {post, query} from '@/utils/request'
import type {R, OnlineQueryParams, SysUserOnline, PageRes} from '@/types'

// 查询在线用户列表
export function list(filters: OnlineQueryParams): Promise<PageRes<SysUserOnline>> {
    return query<PageRes<SysUserOnline>>('/monitor/online/list', filters)
}

// 强退用户
export function forceLogout(tokenId: string): Promise<R<void>> {
    return post<R<void>>('/monitor/online/remove', {tokenId})
}
