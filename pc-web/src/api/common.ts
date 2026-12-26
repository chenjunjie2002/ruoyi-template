import {post} from '@/utils/request'
import axios from 'axios'
import useAppStore from '@/store/modules/app'
import type {R, UploadFileResult, UploadSource, UploadTask} from '@/types/api/common'

interface FileUploadToken {
    host: string
    url: string | null
    key: string
    ticket?: string
    probeTicket?: string
    probeUrl: string
    successActionStatus: number
    fields: { name: string, value: string }[]
}

// 存储服务仅接收签名凭据，不携带应用的登录令牌。
const storage = axios.create({timeout: 120_000, withCredentials: false, withXSRFToken: false})

export function uploadFile({file}: { file: File }, source: UploadSource = 'attachment'): Promise<UploadFileResult> {
    return useAppStore().enqueueUpload(file, source)
}

function fileContent(file: File, signal?: AbortSignal) {
    return new Promise<string>((resolve, reject) => {
        const reader = new FileReader()
        const abort = () => reader.abort()
        reader.onload = () => {
            const url = String(reader.result)
            resolve(url.slice(url.indexOf(',') + 1))
        }
        reader.onerror = () => reject(reader.error)
        reader.onabort = () => reject(new axios.CanceledError('上传已取消'))
        reader.onloadend = () => signal?.removeEventListener('abort', abort)
        signal?.throwIfAborted()
        signal?.addEventListener('abort', abort, {once: true})
        reader.readAsDataURL(file)
    })
}

export async function importExcel(url: string, file: File, updateSupport: boolean, onBusinessError: (msg: string) => void): Promise<R> {
    return post(url, {file: await fileContent(file), updateSupport}, {
        timeout: 120000,
        repeatable: true,
        onBusinessError
    })
}

export async function transferFile(task: UploadTask, file: File, retry: boolean, signal: AbortSignal,
                                   progress: (loaded: number) => void): Promise<UploadFileResult> {
    const {data: token} = await post<R<FileUploadToken>>('/common/uploadToken', {
        fileName: file.name, fileSize: file.size, sourceKey: task.source, uploadId: task.id
    }, {signal, repeatable: true})
    const result = {url: token.url || '', key: token.key}

    // 上次请求可能已成功而浏览器没有收到响应。只在明确不存在时才补传。
    async function alreadyUploaded() {
        const options = {signal, validateStatus: (status: number) => status === 200 || status === 404}
        const response = token.probeTicket
            ? await storage.post(token.probeUrl, {ticket: token.probeTicket}, options)
            : await storage.head(token.probeUrl, options)
        if (response.status === 404) return false
        const size = token.probeTicket ? response.data.data : Number(response.headers['content-length'])
        if (size !== task.size) throw new Error('已上传文件大小不一致')
        return true
    }

    if (retry && await alreadyUploaded()) return result

    // 本地存储使用 JSON，云存储直传遵循厂商签名表单协议。
    let body: FormData | { ticket: string, file: string }
    if (token.ticket) {
        body = {ticket: token.ticket, file: await fileContent(file, signal)}
    } else {
        body = new FormData()
        for (const {name, value} of token.fields) body.append(name, value)
        body.append('file', file)
    }
    const response = await storage.post(token.host, body, {
        signal,
        onUploadProgress: (event: { loaded: number, total?: number }) => {
            // 请求包含签名字段或 Base64 编码，换算到文件字节数。存储服务返回成功前不显示完成。
            if (event.total) progress(Math.min(task.size, Math.round(task.size * event.loaded / event.total)))
        },
        validateStatus: (status: number) => status === token.successActionStatus || status === 409
    })
    if (response.status === 409 && !await alreadyUploaded()) throw new Error('文件上传冲突')
    return result
}
