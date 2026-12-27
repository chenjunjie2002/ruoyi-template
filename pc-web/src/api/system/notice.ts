import {createNoticeApi, type NoticeApi} from '@shared/api/system/notice'
import {apiClient, query, post} from '@/utils/request'
import type {R, PageRes, NoticeReadUserQueryParams, NoticeReadUser} from '@/types'

export const {
    listNotice, getNotice, addNotice, updateNotice, delNotice, listNoticeTop, markNoticeRead
}: NoticeApi = createNoticeApi(apiClient())

// 批量标记已读
export function markNoticeReadAll(ids: string[]): Promise<R<void>> {
    return post<R<void>>('/system/notice/markReadAll', {ids})
}

// 查询公告已读用户列表
export function listNoticeReadUsers(filters: NoticeReadUserQueryParams): Promise<PageRes<NoticeReadUser>> {
    return query<PageRes<NoticeReadUser>>('/system/notice/readUsers/list', filters)
}
