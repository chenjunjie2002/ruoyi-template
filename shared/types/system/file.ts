import type {BasePageDto} from '../common'
import type {UploadSource} from '../upload'

/** 文件资源列表的分页、排序和范围筛选条件。 */
export interface FileQuery extends BasePageDto {
    /**
     * 文件范围，all 全部，mine 本人，business 已引用，unused 未引用，trash 回收站
     *
     * @see [FileScope.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileScope.java)
     */
    scope: string
    /** 文件编号 */
    fileId?: string
    /** 带扩展名的文件名 */
    fileName?: string
    /** 32 位小写十六进制任务编号，须与 uploadName 和 uploadSize 一起传入 */
    uploadId?: string
    /** 签名时的原始文件名，文件改名后仍传原名 */
    uploadName?: string
    /** 签名时的原始字节数 */
    uploadSize?: number
    /** 文件扩展名 */
    extension?: string
    /** 文件大小，单位为字节 */
    fileSize?: string
    /** 上传人编号 */
    ownerId?: string
    /** 上传人账号 */
    ownerName?: string
    /**
     * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
     *
     * @see [uploadSources](../../table-filters.ts)
     * @see [FileSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
     */
    sourceKey?: string
    /** 业务引用次数 */
    referenceCount?: string
    /** 上传时间下限 */
    beginUploadTime?: string
    /** 上传时间上限 */
    endUploadTime?: string
    /** 移入回收站的时间下限 */
    beginTrashTime?: string
    /** 移入回收站的时间上限 */
    endTrashTime?: string
    /**
     * 排序字段，可选 fileName、fileSize、uploadTime、trashTime、extension、ownerName 或 referenceCount
     *
     * @see [FileSortField.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSortField.java)
     */
    sort: string
    /**
     * 排序方向，asc 升序，desc 降序
     *
     * @see [FileSortDirection.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSortDirection.java)
     */
    order: string
}

/**
 * 传输状态，waiting 等待，uploading 上传中，done 完成，failed 失败，cancelled 已取消，interrupted 已中断。刷新或中途关闭页面可能使未完成任务进入 interrupted。
 *
 * @see [uploadStatuses](../../table-filters.ts)
 */
export type UploadStatus = 'waiting' | 'uploading' | 'done' | 'failed' | 'cancelled' | 'interrupted'

/** 只包含本机可持久化的任务元数据，不保存 File、签名、URL 或用户凭证。 */
export interface UploadTask {
    /** 32 位小写十六进制任务编号，重试时复用 */
    id: string
    /**
     * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
     *
     * @see {@link UploadSource}
     * @see [FileSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
     */
    source: UploadSource
    /** 原始文件名 */
    name: string
    /** 原文件字节数 */
    size: number
    /** 校验重选文件的 SHA-256 摘要 */
    hash: string
    /** 原文件最后修改时间，单位为毫秒 */
    modified: number
    /**
     * 传输状态，waiting 等待，uploading 上传中，done 完成，failed 失败，cancelled 已取消，interrupted 已中断
     *
     * @see {@link UploadStatus}
     */
    status: UploadStatus
    /** 创建任务的时间戳，单位为毫秒 */
    createdAt: number
    /** 任务最近更新时间戳，单位为毫秒 */
    updatedAt: number
    /** 已传输的文件字节数 */
    loaded: number
    /** 本次传输速度，单位为字节每秒 */
    speed: number
    /** 任务失败原因 */
    error: string
    /** 发起上传的会话标识，供跨窗口判断任务是否中断 */
    session: string
}

/** 资源中心文件记录，包含可见的归属、引用和回收信息。 */
export interface FileResource {
    /** 文件编号 */
    fileId: string
    /** 带扩展名的文件名 */
    fileName: string
    /** 文件扩展名 */
    extension: string
    /** 文件字节数，未获取到时为空 */
    fileSize: number | null
    /** 上传人编号 */
    ownerId: string
    /** 上传人账号 */
    ownerName?: string
    /**
     * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
     *
     * @see {@link UploadSource}
     * @see [FileSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
     */
    sourceKey: UploadSource
    /** 业务引用次数 */
    referenceCount: number
    /** 文件上传时间，信息不完整时为空 */
    uploadTime: string | null
    /** 移入回收站的时间，正常目录中的文件为空 */
    trashTime: string | null
    /** 读取记录时返回的版本号，更新时原样提交 */
    version: number
    /** 当前用户是否可管理此文件 */
    manageable: boolean
}

/** 具有访问权限的文件引用来源。 */
export interface FileReference {
    /**
     * 引用来源，notice 为通知公告，avatar 为用户头像
     *
     * @see [uploadSources](../../table-filters.ts)
     * @see [FileBusinessType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileBusinessType.java)
     */
    businessType: 'notice' | 'avatar'
    /** 公告或用户的字符串编号 */
    businessId: string
    /** 关联记录的显示名称 */
    businessName: string
}

/** 文件预览或下载使用的短期凭据。 */
export interface FileLink {
    /** 本地存储使用的短期读取票据 */
    ticket?: string
    /** 文件编号 */
    fileId: string
    /** 文件读取地址，本地通过 POST 提交票据，云端使用签名地址 */
    url: string
    /** 访问链接到期时间，Unix 时间戳，单位为毫秒 */
    expiresAt: number
}
