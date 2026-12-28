import {createUserApi, type UserApi} from '@shared/api/system/user'
import {apiClient} from '@/utils/request'
import type {R, UploadFileResult} from '@/types'
import {uploadFile} from '@/api/common'

/** 绑定当前端请求层的用户管理及个人资料接口。 */
const userApi: UserApi = createUserApi(apiClient())
export const {
    listUser, getUser, addUser, updateUser, delUser, getUserProfile, updateUserProfile, updateUserPwd, deptTreeSelect,
    resetUserPwd, changeUserStatus, getAuthRole, updateAuthRole
}: UserApi = userApi

/**
 * 上传头像并绑定到当前用户。 `POST /system/user/profile/avatar`
 *
 * @param blob - 裁剪后的 PNG 图片数据
 * @returns 保存后的头像访问地址
 */
export async function uploadAvatar(blob: Blob): Promise<R<{url: string}>> {
    const file: File = new File([blob], 'avatar.png', {type: 'image/png'})
    const {key}: UploadFileResult = await uploadFile({file}, 'avatar')
    return userApi.saveAvatar(key)
}
