import {post, query} from '@/utils/request'
import type {R, OnlineQueryParams, SysUserOnline, PageRes} from '@/types'

/**
 * 分页查询在线会话。 `POST /monitor/online/list`
 * 按账号、部门、IP 和时间等筛选，按登录时间倒序返回。
 *
 * @param filters - 会话筛选条件和分页参数
 * @returns 在线会话及分页信息
 */
export function list(filters: OnlineQueryParams): Promise<PageRes<SysUserOnline>> {
    return query<PageRes<SysUserOnline>>('/monitor/online/list', filters)
}

/**
 * 强制退出指定会话。 `POST /monitor/online/remove`
 * 删除指定会话的登录缓存，同一账号的其他会话不受影响。
 *
 * @param tokenId - 在线列表返回的会话编号
 * @returns 会话撤销结果，data 为空
 */
export function forceLogout(tokenId: string): Promise<R<void>> {
    return post<R<void>>('/monitor/online/remove', {tokenId})
}
