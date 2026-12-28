import type {HttpClient} from '../client'
import type {NoticeReadUserQueryParams, NoticeReadUser, R, PageRes, NoticeQueryParams, SysNotice, NoticeDetail, SysNoticeTopResult} from '../../types'

/** 通知公告和已读状态的跨端调用接口。 */
export interface NoticeApi {
    /**
     * 分页查询通知公告。 `POST /system/notice/list`
     * 按标题、类型、创建者及发布时间等条件筛选。
     *
     * @param filters - 公告筛选条件和分页参数
     * @returns 通知公告列表及分页信息
     */
    listNotice(filters: NoticeQueryParams): Promise<PageRes<SysNotice>>
    /**
     * 获取通知公告详情。 `POST /system/notice/detail`
     * 读取正文，记录已读状态需另行调用 markRead。
     *
     * @param noticeId - 公告编号
     * @returns 公告详情及版本号
     */
    getNotice(noticeId: string): Promise<R<NoticeDetail>>
    /**
     * 新增通知公告。 `POST /system/notice/add`
     * 保存标题和正文，并登记正文中的文件引用。
     *
     * @param data - 公告标题、类型、正文和状态
     * @returns 公告创建结果，data 为空
     */
    addNotice(data: SysNotice): Promise<R<void>>
    /**
     * 修改通知公告。 `POST /system/notice/edit`
     * 按版本更新公告，提交正文时同步更新文件引用。
     *
     * @param data - 公告编号、版本号及编辑内容
     * @returns 公告修改结果，data 为空
     */
    updateNotice(data: SysNotice): Promise<R<void>>
    /**
     * 删除通知公告。 `POST /system/notice/remove`
     * 同时移除对应的阅读记录并释放正文的文件引用。
     *
     * @param noticeId - 单个公告编号或编号列表
     * @returns 公告删除结果，data 为空
     */
    delNotice(noticeId: string | string[]): Promise<R<void>>
    /**
     * 获取首页最新公告。 `POST /system/notice/listTop`
     * 按创建时间倒序返回最多 5 条正常公告，未读数只统计本次返回的公告。
     *
     * @returns 公告摘要、当前用户的已读标记及未读数
     */
    listNoticeTop(): Promise<R<SysNoticeTopResult>>
    /**
     * 标记公告已读。 `POST /system/notice/markRead`
     * 为当前用户记录阅读状态。重复标记不会新增重复的已读记录。
     *
     * @param noticeId - 已阅读的公告编号
     * @returns 已读标记结果，data 为空
     */
    markNoticeRead(noticeId: string): Promise<R<void>>
    /**
     * 批量标记公告已读。 `POST /system/notice/markReadAll`
     * 只处理 ids 中的公告。包含已删除或已关闭的公告时整批失败。
     *
     * @param ids - 已阅读的公告编号列表
     * @returns 批量标记结果，data 为空
     */
    markNoticeReadAll(ids: string[]): Promise<R<void>>
    /**
     * 分页查询公告已读用户。 `POST /system/notice/readUsers/list`
     * 按公告编号查找阅读记录，关键字可匹配用户账号或昵称。
     *
     * @param filters - 公告编号、用户筛选条件和分页参数
     * @returns 已读用户、阅读时间及分页信息
     */
    listNoticeReadUsers(filters: NoticeReadUserQueryParams): Promise<PageRes<NoticeReadUser>>
}

/**
 * 将通知公告和已读状态接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的通知公告和已读状态接口
 */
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
        },

        markNoticeReadAll(ids: string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/notice/markReadAll', {ids})
        },

        listNoticeReadUsers(filters: NoticeReadUserQueryParams): Promise<PageRes<NoticeReadUser>> {
            return http.query<PageRes<NoticeReadUser>>('/system/notice/readUsers/list', filters)
        }
    }
}
