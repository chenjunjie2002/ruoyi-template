import type {HttpClient, RequestOptions} from './client'
import type {R, PublicUploadToken, TaskUploadToken, UploadSource, UploadToken} from '../types'

/** 公开头像和公告图片的单次上传参数。 */
interface PublicUpload {
    /** 带扩展名的文件名 */
    fileName: string
    /**
     * 图片用途，avatar 为个人头像，notice 为公告配图
     *
     * @see [uploadSources](../table-filters.ts)
     * @see [FileSource.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
     */
    sourceKey: 'avatar' | 'notice'
}

/** 支持按原任务探测和重试的文件上传参数。 */
interface TaskUpload {
    /** 带扩展名的文件名 */
    fileName: string
    /**
     * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
     *
     * @see {@link UploadSource}
     * @see [FileSource.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
     */
    sourceKey: UploadSource
    /** 由 32 个小写十六进制字符组成的任务编号 */
    uploadId: string
    /** 原文件字节数，与任务编号及文件名共同标识重试目标 */
    fileSize: number
}

/**
 * 申请任务上传签名。 `POST /common/uploadToken`
 *
 * @param http - 当前端的 HTTP 客户端
 * @param data - 原始文件名、来源、任务编号和字节数，重试时保持不变
 * @param options - 请求控制选项，可由端内传递取消信号
 * @returns 含上传地址、表单或本地票据和重试探测信息的回执，私有资源的公开地址为空
 */
export function getUploadToken(http: HttpClient, data: TaskUpload, options: RequestOptions): Promise<R<TaskUploadToken>>
/**
 * 申请公开图片上传签名。 `POST /common/uploadToken`
 *
 * @param http - 当前端的 HTTP 客户端
 * @param data - 图片文件名及 avatar 或 notice 来源
 * @returns 含公开访问地址和对象键的上传凭据
 */
export function getUploadToken(http: HttpClient, data: PublicUpload): Promise<R<PublicUploadToken>>
/**
 * 按上传场景申请单个文件的上传签名。 `POST /common/uploadToken`
 *
 * @param http - 当前端的 HTTP 客户端
 * @param data - 原始文件名及来源，任务上传还需提供编号和字节数
 * @param options - 请求控制选项，可由端内传递取消信号
 * @returns 当前上传方式所需的凭据及对象键
 */
export function getUploadToken(http: HttpClient, data: TaskUpload | PublicUpload, options?: RequestOptions): Promise<R<UploadToken>> {
    const {fileName, sourceKey}: TaskUpload | PublicUpload = data
    const payload: TaskUpload | PublicUpload = 'uploadId' in data
        ? {fileName, sourceKey, uploadId: data.uploadId, fileSize: data.fileSize}
        : {fileName, sourceKey: data.sourceKey}
    return http.post<R<UploadToken>>('/common/uploadToken', payload, options)
}
