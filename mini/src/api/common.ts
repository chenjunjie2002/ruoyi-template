import request, {type R} from '@/utils/request'
import upload, {type UploadToken} from '@/utils/upload'
import type {RegionOption} from '@shared/ui-fields'

// 每个文件单独申请签名，文件内容只发送给当前存储服务。
export async function uploadFile(filePath: string, fileName: string, avatar: boolean): Promise<{ key: string; url: string }> {
    const {data: token}: R<UploadToken> = await request<UploadToken>({
        url: '/common/uploadToken',
        data: {fileName, sourceKey: avatar ? 'avatar' : 'notice'}
    })
    await upload(token, filePath)
    return {key: token.key, url: token.url}
}

export function regionOptions(): Promise<R<RegionOption[]>> {
    return request<RegionOption[]>({url: '/system/region/options'})
}
