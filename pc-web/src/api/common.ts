import type {AxiosResponse, AxiosInstance} from 'axios'
import {getUploadToken} from '@shared/api/upload'
import {UPLOAD_TIMEOUT} from '@shared/constants/request'
import type {TaskUploadToken} from '@shared/types/upload'
import {apiClient, post} from '@/utils/request'
import axios from 'axios'
import useAppStore from '@/store/modules/app'
import type {R, UploadFileResult, UploadSource, UploadTask} from '@/types/api/common'

// 存储服务仅接收签名凭据，不携带应用的登录令牌。
const storage: AxiosInstance = axios.create({timeout: UPLOAD_TIMEOUT, withCredentials: false, withXSRFToken: false})

export function uploadFile({file}: {file: File}, source: UploadSource = 'attachment'): Promise<UploadFileResult> {
    return useAppStore().enqueueUpload(file, source)
}

function fileContent(file: File, signal?: AbortSignal): Promise<string> {
    return new Promise<string>((resolve: (value: string | PromiseLike<string>) => void, reject: (reason?: unknown) => void): void => {
        const reader: FileReader = new FileReader()
        const abort: () => void = (): void => reader.abort()
        reader.onload = (): void => {
            const url: string = String(reader.result)
            resolve(url.slice(url.indexOf(',') + 1))
        }
        reader.onerror = (): void => reject(reader.error)
        reader.onabort = (): void => reject(new axios.CanceledError('上传已取消'))
        reader.onloadend = (): void => signal?.removeEventListener('abort', abort)
        signal?.throwIfAborted()
        signal?.addEventListener('abort', abort, {once: true})
        reader.readAsDataURL(file)
    })
}

export async function importExcel(url: string, file: File, updateSupport: boolean, onBusinessError: (msg: string) => void): Promise<R<void>> {
    return post<R<void>>(url, {file: await fileContent(file), updateSupport}, {timeout: UPLOAD_TIMEOUT, repeatable: true, onBusinessError})
}

export async function transferFile(task: UploadTask, file: File, retry: boolean, signal: AbortSignal,
                                   progress: (loaded: number) => void): Promise<UploadFileResult> {
    const options: {signal: AbortSignal, repeatable: boolean} = {signal, repeatable: true}
    const {data: token}: R<TaskUploadToken> = await getUploadToken(apiClient(), {
        fileName: file.name, fileSize: file.size, sourceKey: task.source, uploadId: task.id
    }, options)
    const result: { url: string; key: string } = {url: token.url || '', key: token.key}
    // 上次请求可能已成功而浏览器没有收到响应。只在明确不存在时才补传。
    async function alreadyUploaded(): Promise<boolean> {
        const options: { signal: AbortSignal; validateStatus: (status: number) => status is 200 | 404 } = {signal, validateStatus: (status: number): status is 200 | 404 => status === 200 || status === 404}
        const response: AxiosResponse<R<number>> = token.probeTicket
            ? await storage.post<R<number>>(token.probeUrl, {ticket: token.probeTicket}, options)
            : await storage.head<R<number>>(token.probeUrl, options)
        if (response.status === 404) return false
        const size: number = token.probeTicket ? response.data.data : Number(response.headers['content-length'])
        if (size !== task.size) throw new Error('已上传文件大小不一致')
        return true
    }
    if (retry && await alreadyUploaded()) return result

    // 本地存储使用 JSON，云存储直传遵循厂商签名表单协议。
    let body: FormData | {ticket: string, file: string}
    if (token.ticket) {
        body = {ticket: token.ticket, file: await fileContent(file, signal)}
    } else {
        body = new FormData()
        for (const {name, value} of token.fields) body.append(name, value)
        body.append('file', file)
    }
    const response: AxiosResponse<unknown> = await storage.post<unknown>(token.host, body, {
        signal,
        onUploadProgress: (event: {loaded: number, total?: number}): void => {
            // 请求包含签名字段或 Base64 编码，换算到文件字节数。存储服务返回成功前不显示完成。
            if (event.total) progress(Math.min(task.size, Math.round(task.size * event.loaded / event.total)))
        },
        validateStatus: (status: number): boolean => status === token.successActionStatus || status === 409
    })
    if (response.status === 409 && !await alreadyUploaded()) throw new Error('文件上传冲突')
    return result
}
