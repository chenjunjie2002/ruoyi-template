import {post, query} from '@/utils/request'
import type {FileLink, FileReference, FileResource, BasePageDto, R, PageRes, UploadTask} from '@/types/api/common'

/** 文件资源中心接口的路径前缀。 */
const root: string = '/system/file'

/** 文件资源列表的分页、排序和范围筛选条件。 */
interface FileQuery extends BasePageDto {
    /**
     * 文件范围，all 全部，mine 本人，business 已引用，unused 未引用，trash 回收站
     *
     * @see [FileScope.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileScope.java)
     */
    scope: string
    /** 文件编号 */
    fileId?: string
    /** 带扩展名的文件名 */
    fileName?: string
    /** 32 位小写十六进制任务编号，须与 uploadName 和 uploadSize 一起传入 */
    uploadId?: string
    /** 签名时的原始文件名，文件改名后仍传原名 */
    uploadName?: string
    /** 签名时的原始字节数 */
    uploadSize?: number
    /** 文件扩展名 */
    extension?: string
    /** 文件大小，单位为字节 */
    fileSize?: string
    /** 上传人编号 */
    ownerId?: string
    /** 上传人账号 */
    ownerName?: string
    /**
     * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
     *
     * @see [uploadSources](../../../../shared/table-filters.ts)
     * @see [FileSource.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
     */
    sourceKey?: string
    /** 业务引用次数 */
    referenceCount?: string
    /** 上传时间下限 */
    beginUploadTime?: string
    /** 上传时间上限 */
    endUploadTime?: string
    /** 移入回收站的时间下限 */
    beginTrashTime?: string
    /** 移入回收站的时间上限 */
    endTrashTime?: string
    /**
     * 排序字段，可选 fileName、fileSize、uploadTime、trashTime、extension、ownerName 或 referenceCount
     *
     * @see [FileSortField.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSortField.java)
     */
    sort: string
    /**
     * 排序方向，asc 升序，desc 降序
     *
     * @see [FileSortDirection.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSortDirection.java)
     */
    order: string
}

/**
 * 分页查询文件资源。 `POST /system/file/list`
 * 按上传任务查找时须同时提供任务编号、原文件名和原始字节数。
 *
 * @param params - 可见范围、筛选、排序及分页参数，每页最多 100 条
 * @param signal - 可选的取消信号
 * @returns 可见文件、引用次数、管理标记及分页信息
 */
export function listFiles(params: FileQuery, signal?: AbortSignal): Promise<PageRes<FileResource>> {
    return query<PageRes<FileResource>>(root + '/list', params, {signal})
}

/**
 * 先查个人文件和回收站，未找到时同步目录后再查个人文件。
 *
 * @param task - 原任务，按编号、原文件名和字节数定位，重命名不影响匹配
 * @param signal - 取消本次查找和同步的信号
 * @returns 唯一匹配的资源，未定位到时返回 undefined
 */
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

/**
 * 按游标逐批同步文件目录。 `POST /system/file/sync`
 *
 * @param signal - 停止后续分页并取消在途请求的信号
 * @returns 已配置存储时返回 true，未配置时返回 false
 */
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

/**
 * 批量申请有效期为 120 秒的文件访问链接。 `POST /system/file/links`
 *
 * @param fileIds - 可访问的文件编号，最多 100 个
 * @param preview - 为 true 时请求内联预览，否则请求附件下载
 * @param signal - 可选的取消信号
 * @returns 以文件编号为键的链接映射
 */
export async function fileLinks(fileIds: string[], preview: boolean, signal?: AbortSignal): Promise<Map<string, FileLink>> {
    const {data}: R<FileLink[]> = await query<R<FileLink[]>>(root + '/links', {fileIds, preview}, {signal})
    return new Map<string, FileLink>(data.map((item: FileLink): [string, FileLink] => [item.fileId, item]))
}

/**
 * 查询文件引用明细。 `POST /system/file/reference/detail`
 * 按文件编号和当前用户权限读取引用来源。
 *
 * @param fileId - 文件编号
 * @returns 关联业务的类型、记录编号和名称
 */
export function fileReferences(fileId: string): Promise<R<FileReference[]>> {
    return query<R<FileReference[]>>(root + '/reference/detail', {fileId})
}

/**
 * 重命名文件。 `POST /system/file/rename`
 * 仅可修改未放入回收站的文件，必须保留原扩展名。
 *
 * @param file - 原记录，取文件编号和版本号
 * @param fileName - 保留原扩展名的新文件名
 * @returns 重命名结果，data 为空
 */
export function renameFile(file: FileResource, fileName: string): Promise<R<void>> {
    return post<R<void>>(root + '/rename', {fileId: file.fileId, fileName, version: file.version})
}

/**
 * 将未被引用的文件移入回收站或恢复已回收文件。 `POST /system/file/trash` 或 `POST /system/file/restore`
 *
 * @param fileIds - 待处理的文件编号列表，最多 100 个
 * @param restore - 为 true 时恢复，否则移入回收站
 * @returns 回收或恢复操作回执
 */
export function changeFileTrash(fileIds: string[], restore: boolean): Promise<R<void>> {
    return post<R<void>>(root + (restore ? '/restore' : '/trash'), {fileIds})
}

/**
 * 彻底删除文件。 `POST /system/file/remove`
 * 仅允许删除回收站中上传信息完整且未被引用的文件，同时删除存储对象，无法恢复。
 *
 * @param fileId - 回收站内的单个文件编号
 * @returns 彻底删除结果，data 为空
 */
export function purgeFile(fileId: string): Promise<R<void>> {
    return post<R<void>>(root + '/remove', {fileId})
}

/**
 * 使用云端签名地址或本地读取票据获取文件，不发送应用令牌。
 *
 * @param link - 访问地址及可选的本地读取票据
 * @param signal - 取消读取的信号
 * @returns 状态正常的文件响应
 */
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

/**
 * 解析文件预览地址。
 *
 * @param link - 预览用途的临时访问链接
 * @param signal - 取消读取的信号
 * @returns 云端签名地址或本地 Blob 地址，后者使用完后需调用 URL.revokeObjectURL 释放
 */
export async function previewLink(link: FileLink, signal: AbortSignal): Promise<string> {
    if (!link.ticket) return link.url
    const response: Response = await readResponse(link, signal)
    const blob: Blob = await response.blob()
    signal.throwIfAborted()
    return URL.createObjectURL(blob)
}

/**
 * 下载文件并按响应头和实际字节数校验大小。
 *
 * @param link - 文件访问链接
 * @param signal - 取消下载的信号
 * @param maxSize - 允许读取的最大字节数
 * @returns 非空的原始字节缓冲区，超限或空文件会抛出错误
 */
export async function readObject(link: FileLink, signal: AbortSignal, maxSize: number): Promise<ArrayBuffer> {
    const response: Response = await readResponse(link, signal)
    if (Number(response.headers.get('content-length')) > maxSize) throw new Error('文件下载失败')
    const data: ArrayBuffer = await response.arrayBuffer()
    if (data.byteLength > maxSize || !data.byteLength) throw new Error('文件大小不正确')
    return data
}
