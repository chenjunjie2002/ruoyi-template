import {uploadError} from '@shared/error-code'
import type {R, TaskUploadToken, UploadFileResult} from '@shared/types'
import type {UploadTask} from '@shared/types/system/file'
import {getUploadToken} from '@shared/api/upload'
import {UPLOAD_TIMEOUT} from '@shared/constants/request'
import {allowedExtensions, validateFile} from '@shared/utils/files'
import {sha256} from '@noble/hashes/sha2.js'
import {bytesToHex} from '@noble/hashes/utils.js'
import {guardRequest} from './version'
import {apiClient} from './request'

/** 仅在内存中保留的选择结果，H5 使用 File，微信使用临时路径。 */
export interface SelectedFile {
    /** 含扩展名的原始文件名。 */
    name: string
    /** 原始字节数。 */
    size: number
    /** 微信临时路径。 */
    path?: string
    /** H5 选择的文件。 */
    file?: File
}

/** 当前传输的中止回调及状态验证入口。 */
export interface UploadControl {
    /** 停止正在进行的存储请求。 */
    abort?: () => void
    /** 会话或任务已失效时立即抛错。 */
    check(): void
}

/**
 * 由系统随机源生成上传编号。
 *
 * @returns 32 位十六进制任务编号
 */
export async function newUploadId(): Promise<string> {
    // #ifdef H5
    return bytesToHex(crypto.getRandomValues(new Uint8Array(16)))
    // #endif
    // #ifdef MP-WEIXIN
    const result: WechatMiniprogram.GetRandomValuesSuccessCallbackResult = await wx.getRandomValues({length: 16})
    return bytesToHex(new Uint8Array(result.randomValues))
    // #endif
}

/**
 * 将原头像或公告图片转成独立的任务输入，H5 原始 URL 可由业务页释放。
 *
 * @param path - 临时图片地址
 * @param name - 上传时使用的文件名
 * @returns 可供上传及当次会话重试的文件
 */
export async function loadPicture(path: string, name: string): Promise<SelectedFile> {
    // #ifdef H5
    const blob: Blob = await (await fetch(path)).blob()
    return {name, size: blob.size, file: new File([blob], name, {type: blob.type})}
    // #endif
    // #ifdef MP-WEIXIN
    const info: WechatMiniprogram.GetFileInfoSuccessCallbackResult = await new Promise<WechatMiniprogram.GetFileInfoSuccessCallbackResult>(
        (resolve: (value: WechatMiniprogram.GetFileInfoSuccessCallbackResult) => void, reject: (error: unknown) => void): void => {
            wx.getFileSystemManager().getFileInfo({filePath: path, success: resolve, fail: reject})
        })
    return {path, name, size: info.size}
    // #endif
}

/**
 * 打开系统选择器，多选用于入队，单选用于重试。
 *
 * @param single - 是否仅允许选择一个文件
 * @returns 所选文件列表，用户取消时返回空列表
 */
export async function selectFiles(single: boolean): Promise<SelectedFile[]> {
    // #ifdef H5
    return new Promise<SelectedFile[]>((resolve: (result: SelectedFile[]) => void): void => {
        const picker: HTMLInputElement = document.createElement('input')
        picker.type = 'file'
        picker.multiple = !single
        picker.accept = allowedExtensions.map((ext: string): string => '.' + ext).join(',')
        picker.oncancel = (): void => resolve([])
        picker.onchange = (): void => resolve(Array.from(picker.files || []).map((file: File): SelectedFile =>
            ({file, name: file.name, size: file.size})))
        picker.click()
    })
    // #endif
    // #ifdef MP-WEIXIN
    return new Promise<SelectedFile[]>((resolve: (files: SelectedFile[]) => void, reject: (error: unknown) => void): void => {
        wx.chooseMessageFile({
            count: single ? 1 : 100, type: 'all',
            success: (picked: WechatMiniprogram.ChooseMessageFileSuccessCallbackResult): void => resolve(
                picked.tempFiles.map(({name, path, size}: WechatMiniprogram.ChooseFile): SelectedFile => ({name, path, size}))),
            fail: (error: WechatMiniprogram.GeneralCallbackResult): void => error.errMsg.includes('cancel') ? resolve([]) : reject(error)
        })
    })
    // #endif
}

/**
 * 取上传字节并计算摘要，防止同名同尺寸的新文件被当作旧任务补传。
 *
 * @param item - 选择的原文件
 * @returns 原始字节与小写 SHA-256 摘要
 */
export async function readUpload(item: SelectedFile): Promise<{bytes: ArrayBuffer; hash: string}> {
    validateFile(item)
    let bytes: ArrayBuffer | string | undefined
    // #ifdef H5
    bytes = await item.file?.arrayBuffer()
    // #endif
    // #ifdef MP-WEIXIN
    if (item.path) bytes = wx.getFileSystemManager().readFileSync(item.path)
    // #endif
    if (!(bytes instanceof ArrayBuffer) || bytes.byteLength !== item.size) throw new Error('文件读取失败，请重选文件')
    return {bytes, hash: bytesToHex(sha256(new Uint8Array(bytes)))}
}

/**
 * 重试或存储端冲突时定位原任务，仅在明确不存在时允许补传。
 *
 * @param token - 对象存储或本地存储返回的探测凭据
 * @param size - 原任务字节数
 * @returns 对象已存在且字节数一致时返回 true
 */
async function uploaded(token: TaskUploadToken, size: number): Promise<boolean> {
    const response: UniApp.RequestSuccessCallbackResult = await uni.request({
        url: token.probeUrl, timeout: UPLOAD_TIMEOUT,
        ...(token.probeTicket ? {method: 'POST' as const, data: {ticket: token.probeTicket}} : {method: 'HEAD' as const})
    })
    if (response.statusCode === 404) return false
    if (response.statusCode !== 200) throw new Error('无法核对已上传文件')
    const headers: Record<string, string> = response.header || {}
    const count: unknown = token.probeTicket
        ? (response.data && typeof response.data === 'object' && 'data' in response.data ? response.data.data : undefined)
        : Number(headers['content-length'] ?? headers['Content-Length'])
    if (count !== size) throw new Error('已上传文件大小不一致')
    return true
}

/**
 * 为任务请求签名并向存储服务提交文件。POST /common/uploadToken 只携带任务信息。
 *
 * @param task - 上传记录
 * @param item - 原文件
 * @param bytes - 完成摘要核对的原始字节
 * @param control - 取消与会话检查
 * @param retry - 是否为重试
 * @returns 成功后的对象键和可选公开地址
 */
export async function transfer(task: UploadTask, item: SelectedFile, bytes: ArrayBuffer, control: UploadControl,
                               retry: boolean): Promise<UploadFileResult> {
    const {data: token}: R<TaskUploadToken> = await getUploadToken(apiClient(), {
        fileName: task.name, fileSize: task.size, sourceKey: task.source, uploadId: task.id
    }, {repeatable: true})
    control.check()
    const result: UploadFileResult = {url: token.url || '', key: token.key}
    if (retry && await uploaded(token, task.size)) return result
    control.check()
    return guardRequest<UploadFileResult>(async (): Promise<UploadFileResult> => {
        const start: number = Date.now()
        const status: number = await new Promise<number>((resolve: (value: number) => void, reject: (error: unknown) => void): void => {
            control.check()
            const success: (response: {statusCode: number}) => void = ({statusCode}: {statusCode: number}): void => resolve(statusCode)
            const options: {url: string; timeout: number; success: typeof success; fail: typeof reject} =
                {url: token.host, timeout: UPLOAD_TIMEOUT, success, fail: reject}
            if (token.ticket) {
                const request: UniApp.RequestTask = uni.request({...options, method: 'POST',
                    data: {ticket: token.ticket, file: uni.arrayBufferToBase64(bytes)}})
                control.abort = (): void => request.abort()
                return
            }
            const formData: Record<string, string> = Object.fromEntries(token.fields.map(
                ({name, value}: {name: string; value: string}): [string, string] => [name, value]))
            // uni-app H5 的单文件分支要求 filePath，直接传 File 时使用 files 数组。
            const upload: UniApp.UploadTask = uni.uploadFile({...options, name: 'file', formData,
                ...(item.file ? {files: [{name: 'file', file: item.file}]} : {filePath: item.path})})
            control.abort = (): void => upload.abort()
            upload.onProgressUpdate(({progress}: UniApp.OnProgressUpdateResult): void => {
                if (task.status !== 'uploading') return
                task.loaded = Math.min(task.size, Math.round(task.size * progress / 100))
                task.speed = Math.round(task.loaded * 1000 / Math.max(1, Date.now() - start))
            })
        })
        control.check()
        if (status !== token.successActionStatus && !(status === 409 && await uploaded(token, task.size))) throw new Error(uploadError)
        return result
    })
}
