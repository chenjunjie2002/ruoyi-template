import {createNoticeApi, type NoticeApi} from '@shared/api/system/notice'
import {apiClient} from '@/utils/request'

export const {
    listNotice, getNotice, addNotice, updateNotice, delNotice, listNoticeTop, markNoticeRead,
    markNoticeReadAll, listNoticeReadUsers
}: NoticeApi = createNoticeApi(apiClient())
