import {createUserApi, type UserApi} from '@shared/api/system/user'
import type {R, UploadFileResult} from '@shared/types'
import {apiClient} from '@/utils/request'
import {uploadFile} from '@/api/common'

export type {ProfileUser, UserProfileResult as UserProfile} from '@shared/types/system/user'

/** 绑定当前端请求层的用户管理及个人资料接口。 */
export const userApi: UserApi = createUserApi(apiClient())
export const {getUserProfile, updateUserProfile, updateUserPwd}: UserApi = userApi

/**
 * 上传头像并绑定到当前用户。 `POST /system/user/profile/avatar`
 *
 * @param filePath - 裁剪后的 PNG 临时文件路径
 * @returns 保存后的头像访问地址
 */
export async function uploadAvatar(filePath: string): Promise<R<{url: string}>> {
    const {key}: UploadFileResult = await uploadFile(filePath, 'avatar.png', true)
    return userApi.saveAvatar(key)
}
