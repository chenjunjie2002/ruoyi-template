import type {ButtonAction} from '@shared/button-actions'

export interface TableColumn {
    key: string
    title?: string
    icon?: string
    weight?: number
    sortable?: boolean
    align?: string
    class?: string
}

// false 隐藏无权限入口，null 表示操作暂不可用。
export type RowActions = Partial<Record<ButtonAction, false | null | (() => unknown)>>
export interface FilterControls {
    resetFields: () => void
    resetApplied: () => void
}

/** API 通用响应类型 */
export interface R<T = void> {
    /** 状态码 */
    code: number
    /** 返回内容 */
    msg: string
    /** 数据对象 */
    data: T
}

export interface BasePageDto {
    pageNum: number
    pageSize: number
}

export interface PageRes<T> extends BasePageDto {
    total: number
    pages: number
    data: T[]
    code: number
    message: string
}

/** Entity基类 */
export interface BaseEntity {
    /** 编辑时提交读取记录时的版本 */
    version?: number
    /** 创建者 */
    createBy?: string
    /** 创建时间 */
    createTime?: string
    /** 更新者 */
    updateBy?: string
    /** 更新时间 */
    updateTime?: string
    /** 备注 */
    remark?: string
}

/** Treeselect树结构类型 */
export interface TreeSelect {
    /** 节点ID */
    id?: string
    /** 节点名称 */
    label?: string
    /** 节点禁用 */
    disabled: boolean
    /** 子节点 */
    children: TreeSelect[]
}

/** 显隐列信息 */
export interface TableColumnMenu {
    items: { key: string, label: string, visible: boolean, locked: boolean }[]
    toggle: (key: string) => void
    reset: () => void
    selection?: { total: number, clearable: number, clearPage: () => void }
}

/** 文件上传响应数据 */
export interface UploadFileResult {
    key: string
    url: string
}


export type UploadSource = 'resource' | 'attachment' | 'notice' | 'avatar'
export type UploadStatus = 'waiting' | 'uploading' | 'done' | 'failed' | 'cancelled' | 'interrupted'

/** 只包含浏览器可持久化的任务元数据，不保存 File、签名、URL 或用户凭证。 */
export interface UploadTask {
    id: string
    source: UploadSource
    name: string
    size: number
    hash: string
    modified: number
    status: UploadStatus
    createdAt: number
    updatedAt: number
    loaded: number
    speed: number
    error: string
    session: string
}

export interface FileResource {
    fileId: string
    fileName: string
    extension: string
    fileSize: number | null
    ownerId: string
    ownerName?: string
    sourceKey: UploadSource
    referenceCount: number
    uploadTime: string | null
    trashTime: string | null
    version: number
    manageable: boolean
}

export interface FileReference {
    businessType: 'notice' | 'avatar'
    businessId: string
    businessName: string
}

export interface FileLink {
    ticket?: string
    fileId: string
    url: string
    expiresAt: number
}
