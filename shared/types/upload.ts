/**
 * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
 *
 * @see [uploadSources](../table-filters.ts)
 * @see [FileSource.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
 */
export type UploadSource = 'resource' | 'attachment' | 'notice' | 'avatar'

/** 完成存储上传后供业务关联的文件标识和访问地址。 */
export interface UploadFileResult {
    /** 存储对象键，用于后续业务关联 */
    key: string
    /** 公开访问地址，无公开地址时为空字符串 */
    url: string
}

/** 单文件上传凭据。按 ticket 是否存在选择本地 JSON 或云端表单上传。 */
export interface UploadToken {
    /** 实际接收文件的存储服务地址 */
    host: string
    /** 存储对象键，用于后续业务关联 */
    key: string
    /** 本地存储的上传票据，存在时使用 JSON 上传 */
    ticket?: string
    /** 公开访问地址，私有资源为 null */
    url: string | null
    /** 上传成功时存储服务返回的 HTTP 状态码 */
    successActionStatus: number
    /** 按原顺序提交的云存储签名表单字段，文件放在最后 */
    fields: {
        /** 存储表单字段名 */
        name: string,
        /** 签名服务返回的字段原值 */
        value: string
    }[]
}

// 公开图片可以直接访问，带上传任务编号时另外签发探测地址。
/** 公开图片上传凭据，包含可直接展示的地址。 */
export interface PublicUploadToken extends UploadToken {
    /** 公开图片上传完成后可访问的地址 */
    url: string
}

/** 带上传任务编号时签发的上传凭据和重试探测信息。 */
export interface TaskUploadToken extends UploadToken {
    /** 重试前的探测地址，本地使用 POST，云端使用 HEAD */
    probeUrl: string
    /** 本地探测专用票据，作为请求体的 ticket 提交 */
    probeTicket?: string
}
