import {post, query} from '@/utils/request'
import type {FileLink, FileReference, FileResource, BasePageDto, R, PageRes, UploadTask} from '@/types/api/common'

const root: string = '/system/file'

interface FileQuery extends BasePageDto {
    scope: string
    fileId?: string
    fileName?: string
    uploadId?: string
    uploadName?: string
    uploadSize?: number
    extension?: string
    fileSize?: string
    ownerId?: string
    ownerName?: string
    sourceKey?: string
    referenceCount?: string
    beginUploadTime?: string
    endUploadTime?: string
    beginTrashTime?: string
    endTrashTime?: string
    sort: string
    order: string
}

export function listFiles(params: FileQuery, signal?: AbortSignal): Promise<PageRes<FileResource>> {
    return query<PageRes<FileResource>>(root + '/list', params, {signal})
}

export async function findUploadedFile(task: UploadTask, signal: AbortSignal): Promise<FileResource | undefined> {
    // 原始任务信息由服务端结合当前用户还原对象键，文件重命名不影响定位。
    const lookup: (scope: 'mine' | 'trash') => Promise<FileResource | undefined> = async (scope: 'mine' | 'trash'): Promise<FileResource | undefined> => {
        const result: PageRes<FileResource> = await listFiles({
            scope, uploadId: task.id, uploadName: task.name, uploadSize: task.size,
            pageNum: 1, pageSize: 1, sort: 'uploadTime', order: 'desc'
        }, signal)
        return result.total === 1 ? result.data[0] : undefined
    }
    const file: FileResource | undefined = await lookup('mine') ?? await lookup('trash')
    if (file) return file
    // 在其他页面完成的上传可能尚未登记到文件目录。
    if (await syncFiles(signal)) return lookup('mine')
}

export async function syncFiles(signal: AbortSignal): Promise<boolean> {
    let cursor: string | null = null
    do {
        const {data}: R<{configured: boolean, continuationToken: string | null}> = await post<R<{configured: boolean, continuationToken: string | null}>>(
            root + '/sync', {continuationToken: cursor}, {signal, timeout: 30_000, repeatable: true})
        if (!data.configured) return false
        if (cursor && cursor === data.continuationToken) throw new Error('文件目录分页异常')
        cursor = data.continuationToken
    } while (cursor && !signal.aborted)
    return true
}

export async function fileLinks(fileIds: string[], preview: boolean, signal?: AbortSignal): Promise<Map<string, FileLink>> {
    const {data}: R<FileLink[]> = await query<R<FileLink[]>>(root + '/links', {fileIds, preview}, {signal})
    return new Map<string, FileLink>(data.map((item: FileLink): [string, FileLink] => [item.fileId, item]))
}

export function fileReferences(fileId: string): Promise<R<FileReference[]>> {
    return query<R<FileReference[]>>(root + '/reference/detail', {fileId})
}

export function renameFile(file: FileResource, fileName: string): Promise<R<void>> {
    return post<R<void>>(root + '/rename', {fileId: file.fileId, fileName, version: file.version})
}

export function changeFileTrash(fileIds: string[], restore: boolean): Promise<R<void>> {
    return post<R<void>>(root + (restore ? '/restore' : '/trash'), {fileIds})
}

export function purgeFile(fileId: string): Promise<R<void>> {
    return post<R<void>>(root + '/remove', {fileId})
}

// 仅向签名地址发送存储凭据。云存储由浏览器直接读取，本地存储通过 POST 返回文件流。
async function readResponse({url, ticket}: FileLink, signal: AbortSignal): Promise<Response> {
    const options: RequestInit = {signal, credentials: 'omit', referrerPolicy: 'no-referrer', cache: 'no-store'}
    if (ticket) {
        options.method = 'POST'
        options.headers = {'Content-Type': 'application/json'}
        options.body = JSON.stringify({ticket})
    }
    const response: Response = await fetch(url, options)
    if (!response.ok) throw new Error('文件下载失败')
    return response
}

export async function previewLink(link: FileLink, signal: AbortSignal): Promise<string> {
    if (!link.ticket) return link.url
    const response: Response = await readResponse(link, signal)
    const blob: Blob = await response.blob()
    signal.throwIfAborted()
    return URL.createObjectURL(blob)
}

export async function readObject(link: FileLink, signal: AbortSignal, maxSize: number): Promise<ArrayBuffer> {
    const response: Response = await readResponse(link, signal)
    if (Number(response.headers.get('content-length')) > maxSize) throw new Error('文件下载失败')
    const data: ArrayBuffer = await response.arrayBuffer()
    if (data.byteLength > maxSize || !data.byteLength) throw new Error('文件大小不正确')
    return data
}
