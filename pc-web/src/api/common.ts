import request from '@/utils/request'
import axios from 'axios'
import useAppStore from '@/store/modules/app'
import type {R, UploadFileResult, UploadSource, UploadTask} from '@/types/api/common'

interface FileUploadToken {
    host: string
    url: string | null
    key: string
    probeUrl: string
    successActionStatus: number
    fields: {name: string, value: string}[]
}

// 存储服务只接收签名表单，不携带应用的登录令牌。
const storage = axios.create({timeout: 120_000, withCredentials: false, withXSRFToken: false})

export function uploadFile({file}: {file: File}, source: UploadSource = 'attachment'): Promise<UploadFileResult> {
    return useAppStore().enqueueUpload(file, source)
}

export async function transferFile(task: UploadTask, file: File, retry: boolean, signal: AbortSignal,
                                   progress: (loaded: number) => void): Promise<UploadFileResult> {
    const {data: token}: R<FileUploadToken> = await request({
        url: '/common/uploadToken',
        method: 'post',
        headers: {repeatSubmit: false},
        signal,
        data: {fileName: file.name, fileSize: file.size, sourceKey: task.source, uploadId: task.id}
    })
    const result = {url: token.url || '', key: token.key}
    // 上次请求可能已成功而浏览器没有收到响应。只在明确不存在时才补传。
    async function alreadyUploaded() {
        const response = await storage.head(token.probeUrl, {
            signal, validateStatus: (status: number) => status === 200 || status === 404
        })
        if (response.status === 404) return false
        if (Number(response.headers['content-length']) !== task.size) throw new Error('已上传文件大小不一致')
        return true
    }
    if (retry && await alreadyUploaded()) return result

    const body = new FormData()
    for (const {name, value} of token.fields) body.append(name, value)
    body.append('file', file)
    const response = await storage.post(token.host, body, {
        signal,
        onUploadProgress: (event: {loaded: number, total?: number}) => {
            // multipart 请求包含表单字段，换算到文件字节数。存储服务返回成功前不显示完成。
            if (event.total) progress(Math.min(task.size, Math.round(task.size * event.loaded / event.total)))
        },
        validateStatus: (status: number) => status === token.successActionStatus || status === 409
    })
    if (response.status === 409 && !await alreadyUploaded()) throw new Error('文件上传冲突')
    return result
}
