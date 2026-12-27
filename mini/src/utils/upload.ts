import {uploadError} from '@shared/error-code'
import type {PublicUploadToken as UploadToken} from '@shared/types/upload'
import {MAX_UPLOAD_BYTES, UPLOAD_TIMEOUT as uploadTimeout} from '@shared/constants/request'
import {guardRequest} from './version'
import {toast} from './common'


/**
 * 校验本地上传文件非空且不超过大小限制，失败时提示并终止上传。
 *
 * @param bytes - 文件字节数
 */
function checkSize(bytes: number): void {
    if (bytes > 0 && bytes <= MAX_UPLOAD_BYTES) return
    const message: string = '文件不能为空且大小不得超过 10 MiB'
    toast(message)
    throw Object.assign(new Error(message), {notified: true})
}

/**
 * 在 H5 或微信小程序读取文件，并校验大小。
 *
 * @param path - 临时文件路径
 * @returns 供本地存储接口提交的 Base64 正文
 */
async function readBase64(path: string): Promise<string> {
    // #ifdef H5
    const blob: Blob = await (await fetch(path)).blob()
    checkSize(blob.size)
    return new Promise<string>((resolve: (value: string) => void, reject: (reason?: unknown) => void): void => {
        const reader: FileReader = new FileReader()
        reader.onload = (): void => resolve(String(reader.result).split(',')[1])
        reader.onerror = (): void => reject(reader.error)
        reader.readAsDataURL(blob)
    })
    // #endif
    // #ifdef MP-WEIXIN
    const fs: WechatMiniprogram.FileSystemManager = wx.getFileSystemManager()
    const bytes: number = await new Promise<number>((resolve: (value: number) => void, reject: (reason?: unknown) => void): void => {
        fs.getFileInfo({filePath: path, success: (result: WechatMiniprogram.GetFileInfoSuccessCallbackResult): void => resolve(result.size), fail: reject})
    })
    checkSize(bytes)
    return new Promise<string>((resolve: (value: string) => void, reject: (reason?: unknown) => void): void => {
        fs.readFile({
            filePath: path,
            encoding: 'base64',
            success: (result: WechatMiniprogram.ReadFileSuccessCallbackResult): void => resolve(String(result.data)),
            fail: reject
        })
    })
    // #endif
}

/**
 * 以本地票据或云端签名表单上传公开图片，不附带应用令牌。
 *
 * @param token - 本次上传凭据及服务地址
 * @param filePath - H5 或小程序临时文件路径
 * @returns 存储服务返回签名中约定的成功状态码后完成
 */
export default function upload(token: UploadToken, filePath: string): Promise<void> {
    return guardRequest<void>(async (): Promise<void> => {
        if (token.ticket) {
            const {statusCode}: UniApp.RequestSuccessCallbackResult = await uni.request({
                url: token.host,
                method: 'POST',
                data: {ticket: token.ticket, file: await readBase64(filePath)},
                timeout: uploadTimeout
            })
            if (statusCode !== token.successActionStatus) throw new Error(uploadError)
            return
        }
        const formData: { [k: string]: string } = Object.fromEntries(token.fields.map(({name, value}: { name: string; value: string }): [string, string] => [name, value]))
        const {statusCode}: UniApp.UploadFileSuccessCallbackResult = await uni.uploadFile({
            url: token.host,
            filePath,
            name: 'file',
            formData,
            timeout: uploadTimeout
        })
        if (statusCode !== token.successActionStatus) throw new Error(uploadError)
    })
}
