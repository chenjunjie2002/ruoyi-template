import type {HttpClient, RequestOptions} from './client'
import type {R, PublicUploadToken, TaskUploadToken, UploadSource, UploadToken} from '../types'

interface PublicUpload {
    fileName: string
    sourceKey: 'avatar' | 'notice'
}

interface TaskUpload {
    fileName: string
    sourceKey: UploadSource
    uploadId: string
    fileSize: number
}

export function getUploadToken(http: HttpClient, data: TaskUpload, options: RequestOptions): Promise<R<TaskUploadToken>>
export function getUploadToken(http: HttpClient, data: PublicUpload): Promise<R<PublicUploadToken>>
export function getUploadToken(http: HttpClient, data: TaskUpload | PublicUpload, options?: RequestOptions): Promise<R<UploadToken>> {
    const {fileName, sourceKey}: TaskUpload | PublicUpload = data
    const payload: TaskUpload | PublicUpload = 'uploadId' in data
        ? {fileName, sourceKey, uploadId: data.uploadId, fileSize: data.fileSize}
        : {fileName, sourceKey: data.sourceKey}
    return http.post<R<UploadToken>>('/common/uploadToken', payload, options)
}
