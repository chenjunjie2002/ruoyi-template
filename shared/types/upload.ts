export type UploadSource = 'resource' | 'attachment' | 'notice' | 'avatar'

export interface UploadFileResult {
    key: string
    url: string
}

export interface UploadToken {
    host: string
    key: string
    ticket?: string
    url: string | null
    successActionStatus: number
    fields: {name: string, value: string}[]
}

// 公开图片可以直接访问，带上传任务编号时另外签发探测地址。
export interface PublicUploadToken extends UploadToken {
    url: string
}

export interface TaskUploadToken extends UploadToken {
    probeUrl: string
    probeTicket?: string
}
