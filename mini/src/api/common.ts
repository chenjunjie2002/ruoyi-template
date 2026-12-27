import {getUploadToken} from '@shared/api/upload'
import {createRegionApi, type RegionApi} from '@shared/api/system/region'
import type {R, PublicUploadToken, UploadFileResult} from '@shared/types'
import {apiClient} from '@/utils/request'
import upload from '@/utils/upload'

export const {regionOptions}: RegionApi = createRegionApi(apiClient())

// 每个文件单独申请签名，文件内容只发送给当前存储服务。
export async function uploadFile(filePath: string, fileName: string, avatar: boolean): Promise<UploadFileResult> {
    const {data: token}: R<PublicUploadToken> = await getUploadToken(apiClient(), {
        fileName, sourceKey: avatar ? 'avatar' : 'notice'
    })
    await upload(token, filePath)
    return {key: token.key, url: token.url}
}
