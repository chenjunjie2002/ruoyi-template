import type {BaseEntity, BasePageDto} from '../common'

/** 通知公告分页查询参数 */
export interface NoticeQueryParams extends BasePageDto {
    /** 公告标题 */
    noticeTitle?: string
    /** 创建人账号 */
    createBy?: string
    /**
     * 消息类型，1 通知，2 公告
     *
     * @see [NoticeType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/NoticeType.java)
     */
    noticeType?: string
    /** 精确匹配公告编号 */
    filterNoticeId?: string
    /**
     * 公告状态，0 正常，1 关闭
     *
     * @see [NoticeStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/NoticeStatus.java)
     */
    filterStatus?: string
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /** 公告正文关键字 */
    filterNoticeContent?: string
    /** 更新人账号关键字 */
    filterUpdateBy?: string
    /** 更新时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginUpdateTime?: string
    /** 更新时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endUpdateTime?: string
    /** 备注关键字 */
    filterRemark?: string
}

/** 通知公告信息 */
export type SysNotice = BaseEntity & {
    /** 公告编号 */
    noticeId?: string
    /** 公告标题 */
    noticeTitle?: string
    /**
     * 消息类型，1 通知，2 公告
     *
     * @see [NoticeType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/NoticeType.java)
     */
    noticeType?: '1' | '2'
    /** 通知或公告的富文本正文 */
    noticeContent?: string
    /**
     * 公告状态，0 正常，1 关闭
     *
     * @see [NoticeStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/NoticeStatus.java)
     */
    status?: '0' | '1'
    /** 是否已读 */
    isRead?: boolean
}

/** 首页通知摘要及当前用户的已读标记。 */
export type NoticeItem = SysNotice & Required<Pick<SysNotice,
    'noticeId' | 'noticeTitle' | 'createBy' | 'createTime' | 'isRead'>>
/** 包含富文本正文的通知或公告详情。 */
export type NoticeDetail = SysNotice & {
    /** 通知或公告的富文本正文 */
    noticeContent: string
}

/** 首页最新公告以及本次返回记录中的未读数量。 */
export interface SysNoticeTopResult {
    /** 按创建时间倒序排列的正常公告，最多 5 条 */
    notices: NoticeItem[]
    /** 本次返回的公告中当前账号尚未阅读的数量 */
    unreadCount: number
}

/** 公告已读用户查询参数 */
export interface NoticeReadUserQueryParams extends BasePageDto {
    /** 公告编号 */
    noticeId?: string
    /** 用户账号或昵称关键字 */
    keyword?: string
    /** 用户账号关键字 */
    filterUserName?: string
    /** 用户昵称关键字 */
    filterNickName?: string
    /** 部门名称关键字 */
    filterDeptName?: string
    /** 手机号码关键字 */
    filterPhonenumber?: string
    /** 阅读时间下限 */
    beginReadTime?: string
    /** 阅读时间上限 */
    endReadTime?: string
    /** 精确匹配已读记录编号 */
    filterReadId?: string
    /** 精确匹配用户编号 */
    filterUserId?: string
}

/** 公告已读用户 */
export interface NoticeReadUser {
    /** 阅读记录编号 */
    readId?: string
    /** 用户编号 */
    userId?: string
    /** 用户账号 */
    userName?: string
    /** 用户昵称 */
    nickName?: string
    /** 部门名称 */
    deptName?: string
    /** 手机号码 */
    phonenumber?: string
    /** 用户阅读时间 */
    readTime?: string
}
