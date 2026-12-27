import type {UploadSource} from '@shared/types/upload'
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

export type * from '@shared/types/common'
export type {UploadFileResult, UploadSource} from '@shared/types/upload'

/** 显隐列信息 */
export interface TableColumnMenu {
    items: { key: string, label: string, visible: boolean, locked: boolean }[]
    toggle: (key: string) => void
    reset: () => void
    selection?: { total: number, clearable: number, clearPage: () => void }
}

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
