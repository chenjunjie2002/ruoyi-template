import {post, query} from '@/utils/request'
import type {
    R,
    NoticeQueryParams,
    NoticeReadUser,
    NoticeReadUserQueryParams,
    SysNotice,
    SysNoticeTopResult,
    PageRes
} from '@/types'

// 查询公告列表
export function listNotice(filters: NoticeQueryParams): Promise<PageRes<SysNotice>> {
    return query<PageRes<SysNotice>>('/system/notice/list', filters)
}

// 查询公告详细
export function getNotice(noticeId: string): Promise<R<SysNotice>> {
    return query<R<SysNotice>>('/system/notice/detail', {noticeId})
}

// 新增公告
export function addNotice(data: SysNotice): Promise<R> {
    const {noticeTitle, noticeType, noticeContent, status, remark}: typeof data = data
    return post<R>('/system/notice/add', {noticeTitle, noticeType, noticeContent, status, remark})
}

// 修改公告
export function updateNotice(data: SysNotice): Promise<R> {
    const {version, noticeId, noticeTitle, noticeType, noticeContent, status, remark}: typeof data = data
    return post<R>('/system/notice/edit', {version, noticeId, noticeTitle, noticeType, noticeContent, status, remark})
}

// 删除公告
export function delNotice(noticeId: string | string[]): Promise<R> {
    return post<R>('/system/notice/remove', {noticeIds: Array.isArray(noticeId) ? noticeId : [noticeId]})
}

// 首页顶部公告列表（带已读状态）
export function listNoticeTop(): Promise<R<SysNoticeTopResult>> {
    return query<R<SysNoticeTopResult>>('/system/notice/listTop')
}

// 标记公告已读
export function markNoticeRead(noticeId: string): Promise<R> {
    return post<R>('/system/notice/markRead', {noticeId})
}

// 批量标记已读
export function markNoticeReadAll(ids: string[]): Promise<R> {
    return post<R>('/system/notice/markReadAll', {ids})
}

// 查询公告已读用户列表
export function listNoticeReadUsers(filters: NoticeReadUserQueryParams): Promise<PageRes<NoticeReadUser>> {
    return query<PageRes<NoticeReadUser>>('/system/notice/readUsers/list', filters)
}
