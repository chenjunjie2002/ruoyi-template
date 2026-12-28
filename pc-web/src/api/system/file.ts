import {apiClient} from '@/utils/request'
import {createFileApi, type FileApi} from '@shared/api/system/file'
import type {FileLink} from '@/types/api/common'

export const {listFiles, findUploadedFile, syncFiles, fileLinks, fileReferences, renameFile, changeFileTrash, purgeFile}: FileApi = createFileApi(apiClient())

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
