import request from '@/utils/request'
import type {
    R,
    NoticeQueryParams,
    NoticeReadUser,
    NoticeReadUserQueryParams,
    SysNotice,
    SysNoticeTopResult,
    TableDataInfo
} from '@/types'

// 查询公告列表
export function listNotice(query: NoticeQueryParams): Promise<TableDataInfo<SysNotice>> {
    return request({
        url: '/system/notice/list',
        method: 'get',
        params: query
    })
}

// 查询公告详细
export function getNotice(noticeId: string): Promise<R<SysNotice>> {
    return request({
        url: '/system/notice/' + noticeId,
        method: 'get'
    })
}

// 新增公告
export function addNotice(data: SysNotice): Promise<R> {
    const {noticeTitle, noticeType, noticeContent, status, remark} = data
    return request({
        url: '/system/notice',
        method: 'post',
        data: {noticeTitle, noticeType, noticeContent, status, remark}
    })
}

// 修改公告
export function updateNotice(data: SysNotice): Promise<R> {
    const {noticeId, noticeTitle, noticeType, noticeContent, status, remark} = data
    return request({
        url: '/system/notice',
        method: 'put',
        data: {noticeId, noticeTitle, noticeType, noticeContent, status, remark}
    })
}

// 删除公告
export function delNotice(noticeId: string | string[]): Promise<R> {
    return request({
        url: '/system/notice/' + noticeId,
        method: 'delete'
    })
}

// 首页顶部公告列表（带已读状态）
export function listNoticeTop(): Promise<R<SysNoticeTopResult>> {
    return request({
        url: '/system/notice/listTop',
        method: 'get'
    })
}

// 标记公告已读
export function markNoticeRead(noticeId: string): Promise<R> {
    return request({
        url: '/system/notice/markRead',
        method: 'post',
        params: {noticeId}
    })
}

// 批量标记已读
export function markNoticeReadAll(ids: string): Promise<R> {
    return request({
        url: '/system/notice/markReadAll',
        method: 'post',
        params: {ids}
    })
}

// 查询公告已读用户列表
export function listNoticeReadUsers(query: NoticeReadUserQueryParams): Promise<TableDataInfo<NoticeReadUser>> {
    return request({
        url: '/system/notice/readUsers/list',
        method: 'get',
        params: query
    })
}
