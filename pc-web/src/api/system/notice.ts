import {createNoticeApi, type NoticeApi} from '@shared/api/system/notice'
import {apiClient, query, post} from '@/utils/request'
import type {R, PageRes, NoticeReadUserQueryParams, NoticeReadUser} from '@/types'

export const {
    listNotice, getNotice, addNotice, updateNotice, delNotice, listNoticeTop, markNoticeRead
}: NoticeApi = createNoticeApi(apiClient())

/**
 * 批量标记公告已读。 `POST /system/notice/markReadAll`
 * 只处理 ids 中的公告。包含已删除或已关闭的公告时整批失败。
 *
 * @param ids - 已阅读的公告编号列表
 * @returns 批量标记结果，data 为空
 */
export function markNoticeReadAll(ids: string[]): Promise<R<void>> {
    return post<R<void>>('/system/notice/markReadAll', {ids})
}

/**
 * 分页查询公告已读用户。 `POST /system/notice/readUsers/list`
 * 按公告编号查找阅读记录，关键字可匹配用户账号或昵称。
 *
 * @param filters - 公告编号、用户筛选条件和分页参数
 * @returns 已读用户、阅读时间及分页信息
 */
export function listNoticeReadUsers(filters: NoticeReadUserQueryParams): Promise<PageRes<NoticeReadUser>> {
    return query<PageRes<NoticeReadUser>>('/system/notice/readUsers/list', filters)
}
