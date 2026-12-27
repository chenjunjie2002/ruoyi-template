import type {HttpClient} from '../client'
import type {R, PageRes, NoticeQueryParams, SysNotice, NoticeDetail, SysNoticeTopResult} from '../../types'

export interface NoticeApi {
    listNotice(filters: NoticeQueryParams): Promise<PageRes<SysNotice>>
    getNotice(noticeId: string): Promise<R<NoticeDetail>>
    addNotice(data: SysNotice): Promise<R<void>>
    updateNotice(data: SysNotice): Promise<R<void>>
    delNotice(noticeId: string | string[]): Promise<R<void>>
    listNoticeTop(): Promise<R<SysNoticeTopResult>>
    markNoticeRead(noticeId: string): Promise<R<void>>
}

export function createNoticeApi(http: HttpClient): NoticeApi {
    return {
        // 查询公告列表
        listNotice(filters: NoticeQueryParams): Promise<PageRes<SysNotice>> {
            return http.query<PageRes<SysNotice>>('/system/notice/list', filters)
        },

        // 查询公告详细
        getNotice(noticeId: string): Promise<R<NoticeDetail>> {
            return http.query<R<NoticeDetail>>('/system/notice/detail', {noticeId})
        },

        // 新增公告
        addNotice(data: SysNotice): Promise<R<void>> {
            const {noticeTitle, noticeType, noticeContent, status, remark}: typeof data = data
            return http.post<R<void>>('/system/notice/add', {noticeTitle, noticeType, noticeContent, status, remark})
        },

        // 修改公告
        updateNotice(data: SysNotice): Promise<R<void>> {
            const {version, noticeId, noticeTitle, noticeType, noticeContent, status, remark}: typeof data = data
            return http.post<R<void>>('/system/notice/edit', {version, noticeId, noticeTitle, noticeType, noticeContent, status, remark})
        },

        // 删除公告
        delNotice(noticeId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/notice/remove', {noticeIds: Array.isArray(noticeId) ? noticeId : [noticeId]})
        },

        // 首页顶部公告列表（带已读状态）
        listNoticeTop(): Promise<R<SysNoticeTopResult>> {
            return http.query<R<SysNoticeTopResult>>('/system/notice/listTop')
        },

        // 标记公告已读
        markNoticeRead(noticeId: string): Promise<R<void>> {
            return http.post<R<void>>('/system/notice/markRead', {noticeId})
        }
    }
}
