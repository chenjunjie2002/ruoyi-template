import type {HttpClient, RequestOptions} from '../client'
import type {PageRes, R} from '../../types/common'
import type {FileLink, FileReference, FileResource, FileQuery, UploadTask} from '../../types/system/file'

/** 文件资源中心接口的路径前缀。 */
const root: string = '/system/file'

/** 资源管理、引用和临时访问接口。 */
export interface FileApi {
    /**
     * 分页查询文件资源。 `POST /system/file/list`
     * 按上传任务查找时须同时提供任务编号、原文件名和原始字节数。
     *
     * @param params - 可见范围、筛选、排序及分页参数，每页最多 100 条
     * @param signal - 可选的取消信号
     * @returns 可见文件、引用次数、管理标记及分页信息
     */
    listFiles(params: FileQuery, signal?: AbortSignal): Promise<PageRes<FileResource>>

    /**
     * 先查个人文件和回收站，未找到时同步目录后再查个人文件。
     *
     * @param task - 原任务，按编号、原文件名和字节数定位，重命名不影响匹配
     * @param signal - 取消本次查找和同步的信号
     * @returns 唯一匹配的资源，未定位到时返回 undefined
     */
    findUploadedFile(task: UploadTask, signal?: AbortSignal): Promise<FileResource | undefined>

    /**
     * 按游标逐批同步文件目录。 `POST /system/file/sync`
     *
     * @param signal - 停止后续分页并取消在途请求的信号
     * @returns 已配置存储时返回 true，未配置时返回 false
     */
    syncFiles(signal?: AbortSignal): Promise<boolean>

    /**
     * 批量申请有效期为 120 秒的文件访问链接。 `POST /system/file/links`
     *
     * @param fileIds - 可访问的文件编号，最多 100 个
     * @param preview - 为 true 时请求内联预览，否则请求附件下载
     * @param signal - 可选的取消信号
     * @returns 以文件编号为键的链接映射
     */
    fileLinks(fileIds: string[], preview: boolean, signal?: AbortSignal): Promise<Map<string, FileLink>>

    /**
     * 查询文件引用明细。 `POST /system/file/reference/detail`
     * 按文件编号和当前用户权限读取引用来源。
     *
     * @param fileId - 文件编号
     * @returns 关联业务的类型、记录编号和名称
     */
    fileReferences(fileId: string): Promise<R<FileReference[]>>

    /**
     * 重命名文件。 `POST /system/file/rename`
     * 仅可修改未放入回收站的文件，必须保留原扩展名。
     *
     * @param file - 原记录，取文件编号和版本号
     * @param fileName - 保留原扩展名的新文件名
     * @returns 重命名结果，data 为空
     */
    renameFile(file: FileResource, fileName: string): Promise<R<void>>

    /**
     * 将未被引用的文件移入回收站或恢复已回收文件。 `POST /system/file/trash` 或 `POST /system/file/restore`
     *
     * @param fileIds - 待处理的文件编号列表，最多 100 个
     * @param restore - 为 true 时恢复，否则移入回收站
     * @returns 回收或恢复操作回执
     */
    changeFileTrash(fileIds: string[], restore: boolean): Promise<R<void>>

    /**
     * 彻底删除文件。 `POST /system/file/remove`
     * 仅允许删除回收站中上传信息完整且未被引用的文件，同时删除存储对象，无法恢复。
     *
     * @param fileId - 回收站内的单个文件编号
     * @returns 彻底删除结果，data 为空
     */
    purgeFile(fileId: string): Promise<R<void>>
}

/**
 * 在支持取消的客户端传递信号，小程序不依赖 AbortController。
 *
 * @param signal - PC 请求的可选取消信号
 * @returns 只用于请求控制的参数
 */
function requestOptions(signal?: AbortSignal): RequestOptions & {signal?: AbortSignal} {
    return signal ? {signal} : {}
}

/**
 * 将文件接口绑定到当前端的会话。
 *
 * @param http - 管理请求权限和异常的客户端
 * @returns 可供 PC 与移动端复用的接口
 */
export function createFileApi(http: HttpClient): FileApi {
    function listFiles(params: FileQuery, signal?: AbortSignal): Promise<PageRes<FileResource>> {
        return http.query<PageRes<FileResource>>(root + '/list', params, requestOptions(signal))
    }

    async function findUploadedFile(task: UploadTask, signal?: AbortSignal): Promise<FileResource | undefined> {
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

    async function syncFiles(signal?: AbortSignal): Promise<boolean> {
        const seen: Set<string> = new Set<string>()
        let cursor: string | null = null
        do {
            const {data}: R<{configured: boolean, continuationToken: string | null}> = await http.post<R<{configured: boolean, continuationToken: string | null}>>(
                root + '/sync', {continuationToken: cursor}, {...requestOptions(signal), timeout: 30_000, repeatable: true})
            if (!data.configured) return false
            cursor = data.continuationToken
            if (cursor && seen.has(cursor)) throw new Error('文件目录分页异常')
            if (cursor) seen.add(cursor)
        } while (cursor && !signal?.aborted)
        return true
    }

    async function fileLinks(fileIds: string[], preview: boolean, signal?: AbortSignal): Promise<Map<string, FileLink>> {
        const {data}: R<FileLink[]> = await http.query<R<FileLink[]>>(root + '/links', {fileIds, preview}, requestOptions(signal))
        return new Map<string, FileLink>(data.map((item: FileLink): [string, FileLink] => [item.fileId, item]))
    }

    function fileReferences(fileId: string): Promise<R<FileReference[]>> {
        return http.query<R<FileReference[]>>(root + '/reference/detail', {fileId})
    }

    function renameFile(file: FileResource, fileName: string): Promise<R<void>> {
        return http.post<R<void>>(root + '/rename', {fileId: file.fileId, fileName, version: file.version})
    }

    function changeFileTrash(fileIds: string[], restore: boolean): Promise<R<void>> {
        return http.post<R<void>>(root + (restore ? '/restore' : '/trash'), {fileIds})
    }

    function purgeFile(fileId: string): Promise<R<void>> {
        return http.post<R<void>>(root + '/remove', {fileId})
    }
    return {listFiles, findUploadedFile, syncFiles, fileLinks, fileReferences, renameFile, changeFileTrash, purgeFile}
}
