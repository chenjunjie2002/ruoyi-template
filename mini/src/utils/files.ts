import {Zip, ZipPassThrough, type FlateError} from 'fflate'
import {fileLinks} from '@/api/system/file'
import type {FileLink, FileResource, UploadTask} from '@shared/types/system/file'
import {UPLOAD_TIMEOUT} from '@shared/constants/request'
import {parseTime} from '@shared/ui-fields'
import {sessionCurrent} from './request'
import {getToken} from './auth'

/** 打包下载允许的最大文件数。 */
const maxFiles: number = 100
/** 单次归档最多读取 200 MiB 的原始数据。 */
const maxArchiveBytes: number = 200 * 1024 * 1024
/** Excel 预览最多打开 5 MiB 的工作簿。 */
export const sheetLimit: number = 5 * 1024 * 1024
/** 可预览的媒体类型。 */
export type PreviewKind = 'image' | 'video' | 'excel' | 'pdf' | ''
/** 微信临时文件或 H5 Blob 地址。 */
export interface TemporaryFile {
    /** 用于预览的本机地址。 */
    url: string
    /** 结束预览后释放本地资源。 */
    release(): void
}

/**
 * 根据扩展名判断可用的预览方式。
 *
 * @param extension - 文件后缀
 * @returns 预览类型，不支持时为空
 */
export function previewKind(extension: string): PreviewKind {
    if (['png', 'jpg', 'jpeg', 'gif', 'bmp'].includes(extension)) return 'image'
    if (['mp4', 'avi', 'rmvb'].includes(extension)) return 'video'
    if (['xls', 'xlsx'].includes(extension)) return 'excel'
    return extension === 'pdf' ? 'pdf' : ''
}

/**
 * 过滤当前账号的本机任务。
 *
 * @param task - 任务元数据
 * @param filters - 已应用条件
 * @returns 名称模糊、数值及枚举精确匹配，创建时间含首尾
 */
export function matchesUpload(task: UploadTask, filters: Record<string, string>): boolean {
    const created: string = parseTime(task.createdAt) || ''
    return (!filters.name || task.name.toLowerCase().includes(filters.name.toLowerCase()))
        && (!filters.source || task.source === filters.source)
        && (!filters.size || task.size === Number(filters.size))
        && (!filters.status || task.status === filters.status)
        && (!filters.beginCreatedAt || created >= filters.beginCreatedAt)
        && (!filters.endCreatedAt || created <= filters.endCreatedAt)
}

/**
 * 校验并分配本批次唯一的下载文件名，禁止路径穿越。
 *
 * @param name - 原始文件名
 * @param names - 本批次已使用的文件名集合，保存小写名称
 * @returns 同名时添加序号的文件名
 */
export function uniqueName(name: string, names: Set<string>): string {
    if (!name || /[\/\\:\x00-\x1f]/.test(name) || name === '.' || name === '..') throw new Error('文件名不正确')
    let result: string = name
    const dot: number = name.lastIndexOf('.') > 0 ? name.lastIndexOf('.') : name.length
    for (let i: number = 2; names.has(result.toLowerCase()); i++) {
        result = name.slice(0, dot) + ' (' + i + ')' + name.slice(dot)
    }
    names.add(result.toLowerCase())
    return result
}

/**
 * 读取签名服务返回的临时地址，本地票据仅通过 POST 提交，云端使用 GET。
 *
 * @param item - 目录中的文件信息
 * @param link - 单文件的临时链接
 * @param limit - 允许读取的原始字节数
 * @returns 校验大小后的原始文件
 */
export async function readFile(item: FileResource, link: FileLink, limit: number = Infinity): Promise<ArrayBuffer> {
    if (link.fileId !== item.fileId || link.expiresAt <= Date.now()) throw new Error('文件访问链接已过期')
    const owner: string = getToken()
    const {data, statusCode}: UniApp.RequestSuccessCallbackResult = await uni.request({
        url: link.url, timeout: UPLOAD_TIMEOUT, responseType: 'arraybuffer', dataType: 'text',
        ...(link.ticket ? {method: 'POST' as const, data: {ticket: link.ticket}} : {method: 'GET' as const})
    })
    if (!owner || owner !== getToken() || !sessionCurrent()) throw new Error('账号已切换')
    if (statusCode !== 200 || !(data instanceof ArrayBuffer) || !data.byteLength) throw new Error('文件下载失败')
    if (data.byteLength > limit || (item.fileSize != null && data.byteLength !== item.fileSize)) throw new Error('文件大小不正确')
    return data
}

/**
 * 分配预览文件。微信把内容写入独立缓存，H5 不把票据暴露在 URL 中。
 *
 * @param bytes - 已校验的文件字节
 * @param extension - 用于预览的扩展名
 * @returns 本地地址和释放方法
 */
export function temporary(bytes: ArrayBuffer, extension: string): TemporaryFile {
    if (!/^[a-z0-9]+$/i.test(extension)) throw new Error('文件格式不正确')
    // #ifdef H5
    const kind: PreviewKind = previewKind(extension)
    const type: string = kind === 'image' ? 'image/' + (extension === 'jpg' ? 'jpeg' : extension)
        : kind === 'video' ? 'video/' + extension : kind === 'pdf' ? 'application/pdf' : 'application/octet-stream'
    const url: string = URL.createObjectURL(new Blob([bytes], {type}))
    return {url, release: (): void => URL.revokeObjectURL(url)}
    // #endif
    // #ifdef MP-WEIXIN
    const filePath: string = wx.env.USER_DATA_PATH + '/preview-' + Date.now() + '-' + Math.random().toString(36).slice(2) + '.' + extension
    wx.getFileSystemManager().writeFileSync(filePath, bytes)
    return {url: filePath, release: (): void => wx.getFileSystemManager().unlinkSync(filePath)}
    // #endif
}

/**
 * H5 使用原名保存，微信打开系统文件转存面板，由使用者自行选择去向。
 *
 * @param name - 目标文件名
 * @param bytes - 已校验的文件或归档数据
 * @returns 系统完成下载或用户关闭文件面板后结束
 */
async function saveFile(name: string, bytes: ArrayBuffer): Promise<void> {
    const file: TemporaryFile = temporary(bytes, name.split('.').pop() || 'bin')
    // #ifdef H5
    const element: HTMLAnchorElement = document.createElement('a')
    element.download = name
    element.href = file.url
    element.click()
    setTimeout(file.release, 60_000)
    // #endif
    // #ifdef MP-WEIXIN
    try {
        await wx.shareFileMessage({filePath: file.url, fileName: name})
    } finally {
        file.release()
    }
    // #endif
}

/**
 * 按需续签后逐个下载，支持打包和同名文件，部分失败时列出失败项。
 *
 * @param items - 当前选择的目录项
 * @param archive - 是否合并成 ZIP
 * @param report - 下载进度
 * @returns 失败的文件名称
 */
export async function downloadFiles(items: FileResource[], archive: boolean, report: (progress: string) => void): Promise<string[]> {
    const total: number = items.reduce((sum: number, item: FileResource): number => sum + (item.fileSize || 0), 0)
    if (!items.length || items.length > maxFiles || (archive && total > maxArchiveBytes)) {
        throw new Error('打包下载最多 100 个文件、200 MB')
    }
    const owner: string = getToken()
    const chunks: Uint8Array[] = []
    const writer: Zip | undefined = archive ? new Zip((error: FlateError | null, part: Uint8Array): void => {
        if (error) throw error
        chunks.push(part)
    }) : undefined
    const failed: string[] = []
    const names: Set<string> = new Set<string>()
    let links: Map<string, FileLink> = new Map<string, FileLink>()
    let size: number = 0
    for (const [index, item] of items.entries()) {
        if (owner !== getToken() || !sessionCurrent()) throw new Error('账号已切换')
        report((archive ? '打包下载 ' : '下载 ') + (index + 1) + ' / ' + items.length)
        if ((links.get(item.fileId)?.expiresAt ?? 0) <= Date.now()) {
            links = await fileLinks(items.slice(index).map((entry: FileResource): string => entry.fileId), false)
        }
        try {
            const link: FileLink | undefined = links.get(item.fileId)
            if (!link) throw new Error('文件下载失败')
            const bytes: ArrayBuffer = await readFile(item, link, archive ? maxArchiveBytes - size : Infinity)
            const name: string = uniqueName(item.fileName, names)
            if (writer) {
                const entry: ZipPassThrough = new ZipPassThrough(name)
                writer.add(entry)
                entry.push(new Uint8Array(bytes), true)
                size += bytes.byteLength
            } else await saveFile(name, bytes)
        } catch {
            failed.push(item.fileName)
        }
    }
    if (writer && size && owner === getToken() && sessionCurrent()) {
        writer.end()
        const zip: Uint8Array<ArrayBuffer> = new Uint8Array(chunks.reduce((sum: number, part: Uint8Array): number => sum + part.length, 0))
        let offset: number = 0
        for (const chunk of chunks) {
            zip.set(chunk, offset)
            offset += chunk.length
        }
        await saveFile('文件资源_' + Date.now() + '.zip', zip.buffer)
    }
    return failed
}
