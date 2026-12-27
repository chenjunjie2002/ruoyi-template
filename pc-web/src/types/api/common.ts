import type {UploadSource} from '@shared/types/upload'
import type {ButtonAction} from '@shared/button-actions'

/** 表格列的字段绑定、显示样式和排序选项。 */
export interface TableColumn {
    /** 列对应的字段名 */
    key: string
    /** 表头标题 */
    title?: string
    /** 表头图标 */
    icon?: string
    /** 可用宽度的分配权重 */
    weight?: number
    /** 是否支持按该列排序 */
    sortable?: boolean
    /** 单元格对齐方式 */
    align?: string
    /** 列样式类名 */
    class?: string
}

/**
 * 行操作映射，false 隐藏入口，null 暂时禁用，回调表示可执行。
 *
 * @see {@link ButtonAction}
 */
export type RowActions = Partial<Record<ButtonAction, false | null | (() => unknown)>>
/** 筛选器的草稿及已应用条件重置入口。 */
export interface FilterControls {
    /** 重置筛选草稿 */
    resetFields: () => void
    /** 重置已提交的筛选条件 */
    resetApplied: () => void
}

export type * from '@shared/types/common'
export type {UploadFileResult, UploadSource} from '@shared/types/upload'

/** 显隐列信息 */
export interface TableColumnMenu {
    /** 按显示顺序排列的列设置 */
    items: {
        /** 列标识 */
        key: string,
        /** 列名称 */
        label: string,
        /** 是否显示 */
        visible: boolean,
        /** 是否禁止隐藏 */
        locked: boolean
    }[]
    /** 切换指定列的可见性 */
    toggle: (key: string) => void
    /** 恢复列的默认可见性 */
    reset: () => void
    /** 多选统计及本页清空操作 */
    selection?: {
        /** 当前选中记录总数 */
        total: number,
        /** 本页可取消选择的记录数 */
        clearable: number,
        /** 仅取消本页可编辑的选择 */
        clearPage: () => void
    }
}

/**
 * 传输状态，waiting 等待，uploading 上传中，done 完成，failed 失败，cancelled 已取消，interrupted 已中断。刷新或中途关闭页面可能使未完成任务进入 interrupted。
 *
 * @see [uploadStatuses](../../../../shared/table-filters.ts)
 */
export type UploadStatus = 'waiting' | 'uploading' | 'done' | 'failed' | 'cancelled' | 'interrupted'

/** 只包含浏览器可持久化的任务元数据，不保存 File、签名、URL 或用户凭证。 */
export interface UploadTask {
    /** 32 位小写十六进制任务编号，重试时复用 */
    id: string
    /**
     * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
     *
     * @see {@link UploadSource}
     * @see [FileSource.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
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
    /** 发起上传的标签页标识，供跨窗口判断任务是否中断 */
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
     * @see [FileSource.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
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
     * @see [uploadSources](../../../../shared/table-filters.ts)
     * @see [FileBusinessType.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileBusinessType.java)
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
