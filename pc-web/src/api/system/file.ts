import request from '@/utils/request'
import type {FileLink, FileReference, FileResource, PageDomain, R, TableDataInfo} from '@/types/api/common'

const root = '/system/file'

interface FileQuery extends PageDomain {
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

export function listFiles(params: FileQuery): Promise<TableDataInfo<FileResource>> {
    return request({url: root + '/list', method: 'get', params})
}

export async function syncFiles(signal: AbortSignal) {
    let cursor: string | null = null
    do {
        const {data}: R<{configured: boolean, continuationToken: string | null}> = await request({
            url: root + '/sync', method: 'post', data: {continuationToken: cursor}, signal,
            timeout: 30_000, headers: {repeatSubmit: false}
        })
        if (!data.configured) return false
        if (cursor && cursor === data.continuationToken) throw new Error('文件目录分页异常')
        cursor = data.continuationToken
    } while (cursor && !signal.aborted)
    return true
}

export async function fileLinks(fileIds: string[], preview: boolean, signal?: AbortSignal) {
    const {data}: R<FileLink[]> = await request({
        url: root + '/links', method: 'post', headers: {repeatSubmit: false}, data: {fileIds, preview}, signal
    })
    return new Map(data.map(item => [item.fileId, item]))
}

export function fileReferences(fileId: string): Promise<R<FileReference[]>> {
    return request({url: root + '/reference/' + fileId, method: 'get'})
}

export function renameFile(file: FileResource, fileName: string): Promise<R> {
    return request({url: root + '/rename', method: 'put', data: {fileId: file.fileId, fileName, version: file.version}})
}

export function changeFileTrash(fileIds: string[], restore: boolean): Promise<R> {
    return request({url: root + (restore ? '/restore' : '/trash'), method: 'put', data: {fileIds}})
}

export function purgeFile(fileId: string): Promise<R> {
    return request({url: root + '/' + fileId, method: 'delete'})
}
