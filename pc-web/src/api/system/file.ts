import {post, query} from '@/utils/request'
import type {BasePageDto, FileLink, FileReference, FileResource, PageRes, R} from '@/types/api/common'

const root = '/system/file'

interface FileQuery extends BasePageDto {
    scope: string
    fileId?: string
    fileName?: string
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

export function listFiles(params: FileQuery): Promise<PageRes<FileResource>> {
    return query(root + '/list', params)
}

export async function syncFiles(signal: AbortSignal) {
    let cursor: string | null = null
    do {
        const {data}: R<{ configured: boolean, continuationToken: string | null }> = await post(
            root + '/sync', {continuationToken: cursor}, {signal, timeout: 30_000, repeatable: true})
        if (!data.configured) return false
        if (cursor && cursor === data.continuationToken) throw new Error('文件目录分页异常')
        cursor = data.continuationToken
    } while (cursor && !signal.aborted)
    return true
}

export async function fileLinks(fileIds: string[], preview: boolean, signal?: AbortSignal) {
    const {data}: R<FileLink[]> = await query(root + '/links', {fileIds, preview}, {signal})
    return new Map(data.map(item => [item.fileId, item]))
}

export function fileReferences(fileId: string): Promise<R<FileReference[]>> {
    return query(root + '/reference/detail', {fileId})
}

export function renameFile(file: FileResource, fileName: string): Promise<R> {
    return post(root + '/rename', {fileId: file.fileId, fileName, version: file.version})
}

export function changeFileTrash(fileIds: string[], restore: boolean): Promise<R> {
    return post(root + (restore ? '/restore' : '/trash'), {fileIds})
}

export function purgeFile(fileId: string): Promise<R> {
    return post(root + '/remove', {fileId})
}

// 仅向签名地址发送存储凭据。云存储由浏览器直接读取，本地存储通过 POST 返回文件流。
async function readResponse({url, ticket}: FileLink, signal: AbortSignal) {
    const options: RequestInit = {signal, credentials: 'omit', referrerPolicy: 'no-referrer', cache: 'no-store'}
    if (ticket) {
        options.method = 'POST'
        options.headers = {'Content-Type': 'application/json'}
        options.body = JSON.stringify({ticket})
    }
    const response = await fetch(url, options)
    if (!response.ok) throw new Error('文件下载失败')
    return response
}

export async function previewLink(link: FileLink, signal: AbortSignal) {
    if (!link.ticket) return link.url
    const response = await readResponse(link, signal)
    const blob = await response.blob()
    signal.throwIfAborted()
    return URL.createObjectURL(blob)
}

export async function readObject(link: FileLink, signal: AbortSignal, maxSize: number) {
    const response = await readResponse(link, signal)
    if (Number(response.headers.get('content-length')) > maxSize) throw new Error('文件下载失败')
    const data = await response.arrayBuffer()
    if (data.byteLength > maxSize || !data.byteLength) throw new Error('文件大小不正确')
    return data
}
