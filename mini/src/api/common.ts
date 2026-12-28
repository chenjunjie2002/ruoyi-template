import {loadPicture} from '@/utils/upload'
import {createRegionApi, type RegionApi} from '@shared/api/system/region'
import type {UploadFileResult} from '@shared/types'
import {apiClient} from '@/utils/request'
import {useUploads} from '@/store/modules/uploads'

export const {regionOptions}: RegionApi = createRegionApi(apiClient())

/**
 * 为单张图片申请签名并上传至存储服务。 `POST /common/uploadToken`
 *
 * @param filePath - H5 或微信小程序的临时文件路径
 * @param fileName - 带扩展名的文件名，头像使用 PNG
 * @param avatar - 为 true 时上传头像，否则上传公告图片
 * @returns 上传成功后的对象键和公开地址
 */
export async function uploadFile(filePath: string, fileName: string, avatar: boolean): Promise<UploadFileResult> {
    const queue: ReturnType<typeof useUploads> = useUploads()
    const owner: string = queue.owner
    const input: Awaited<ReturnType<typeof loadPicture>> = await loadPicture(filePath, fileName)
    return queue.enqueue(input, avatar ? 'avatar' : 'notice', owner)
}
