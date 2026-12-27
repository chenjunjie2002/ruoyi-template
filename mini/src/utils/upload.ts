import {guardRequest} from './version'
import {toast} from './common'

export interface UploadToken {
    host: string
    url: string
    key: string
    ticket?: string
    successActionStatus: number
    fields: {name: string; value: string}[]
}

const uploadTimeout: number = 120_000
const MAX_UPLOAD_BYTES: number = 10 * 1024 * 1024

function checkSize(bytes: number): void {
    if (bytes > 0 && bytes <= MAX_UPLOAD_BYTES) return
    const message: string = '文件不能为空且大小不得超过 10 MiB'
    toast(message)
    throw Object.assign(new Error(message), {notified: true})
}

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

// 本地存储使用凭证和文件内容，第三方存储使用签名表单。两种上传均不发送登录令牌。
export default function upload(token: UploadToken, filePath: string): Promise<void> {
    return guardRequest<void>(async (): Promise<void> => {
        if (token.ticket) {
            const {statusCode}: UniApp.RequestSuccessCallbackResult = await uni.request({
                url: token.host,
                method: 'POST',
                data: {ticket: token.ticket, file: await readBase64(filePath)},
                timeout: uploadTimeout
            })
            if (statusCode !== token.successActionStatus) throw new Error('上传失败')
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
        if (statusCode !== token.successActionStatus) throw new Error('上传失败')
    })
}
