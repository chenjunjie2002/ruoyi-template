import {createUserApi, type UserApi} from '@shared/api/system/user'
import type {R, UploadFileResult} from '@shared/types'
import {apiClient} from '@/utils/request'
import {uploadFile} from '@/api/common'

export type {ProfileUser, UserProfileResult as UserProfile} from '@shared/types/system/user'

export const userApi: UserApi = createUserApi(apiClient())
export const {getUserProfile, updateUserProfile, updateUserPwd}: UserApi = userApi

export async function uploadAvatar(filePath: string): Promise<R<{url: string}>> {
    const {key}: UploadFileResult = await uploadFile(filePath, 'avatar.png', true)
    return userApi.saveAvatar(key)
}
