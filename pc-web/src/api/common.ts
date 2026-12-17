import request from '@/utils/request'
import axios from 'axios'
import useAppStore from '@/store/modules/app'
import type {UploadFileResult, UploadSource, UploadTask} from '@/types/api/common'

interface OssUploadToken {
    host: string
    url: string | null
    key: string
    probeUrl: string
    signatureVersion: string
    credential: string
    ossDate: string
    successActionStatus: string
    contentType: string
    forbidOverwrite: string
    objectAcl?: string
    policy: string
    signature: string
}

// 使用独立实例直接访问 OSS，不安装应用的令牌和登录拦截器。
const oss = axios.create({timeout: 120_000, withCredentials: false, withXSRFToken: false})

export function uploadFile({file}: {file: File}, source: UploadSource = 'attachment'): Promise<UploadFileResult> {
    return useAppStore().enqueueUpload(file, source)
}

export async function transferFile(task: UploadTask, file: File, retry: boolean, signal: AbortSignal,
                                   progress: (loaded: number) => void): Promise<UploadFileResult> {
    const {data: token}: {data: OssUploadToken} = await request({
        url: '/common/uploadToken',
        method: 'post',
        headers: {repeatSubmit: false},
        signal,
        data: {fileName: file.name, fileSize: file.size, sourceKey: task.source, uploadId: task.id}
    })
    const result = {url: token.url || '', key: token.key}
    // 上次请求可能已成功而浏览器没有收到响应。只在明确不存在时才补传。
    async function alreadyUploaded() {
        const response = await oss.head(token.probeUrl, {
            signal, validateStatus: (status: number) => status === 200 || status === 404
        })
        if (response.status === 404) return false
        if (Number(response.headers['content-length']) !== task.size) throw new Error('已上传文件大小不一致')
        return true
    }
    if (retry && await alreadyUploaded()) return result

    const body = new FormData()
    body.append('key', token.key)
    body.append('x-oss-signature-version', token.signatureVersion)
    body.append('x-oss-credential', token.credential)
    body.append('x-oss-date', token.ossDate)
    body.append('success_action_status', token.successActionStatus)
    body.append('x-oss-content-type', token.contentType)
    body.append('x-oss-forbid-overwrite', token.forbidOverwrite)
    if (token.objectAcl) body.append('x-oss-object-acl', token.objectAcl)
    body.append('policy', token.policy)
    body.append('x-oss-signature', token.signature)
    body.append('file', file)
    const response = await oss.post(token.host, body, {
        signal,
        onUploadProgress: (event: {loaded: number, total?: number}) => {
            // multipart 请求包含表单字段，换算到文件字节数。OSS 返回成功前不显示完成。
            if (event.total) progress(Math.min(task.size, Math.round(task.size * event.loaded / event.total)))
        },
        validateStatus: (status: number) => status === Number(token.successActionStatus) || status === 409
    })
    if (response.status === 409 && !await alreadyUploaded()) throw new Error('文件上传冲突')
    return result
}
