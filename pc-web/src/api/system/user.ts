import {createUserApi, type UserApi} from '@shared/api/system/user'
import {apiClient, query, post} from '@/utils/request'
import type {R, UploadFileResult, SysUserRoles, UserAuthRoleResult} from '@/types'
import {uploadFile} from '@/api/common'

const userApi: UserApi = createUserApi(apiClient())
export const {
    listUser, getUser, addUser, updateUser, delUser, getUserProfile, updateUserProfile, updateUserPwd, deptTreeSelect
}: UserApi = userApi

// 用户密码重置
export function resetUserPwd(userId: string, password: string): Promise<R<void>> {
    const data: { userId: string; password: string } = {
        userId,
        password
    }
    return post<R<void>>('/system/user/resetPwd', data)
}

// 用户状态修改
export function changeUserStatus(userId: string, status: string, version: number): Promise<R<void>> {
    const data: { userId: string; status: string; version: number } = {
        userId,
        status,
        version
    }
    return post<R<void>>('/system/user/changeStatus', data)
}

export async function uploadAvatar(blob: Blob): Promise<R<{url: string}>> {
    const file: File = new File([blob], 'avatar.png', {type: 'image/png'})
    const {key}: UploadFileResult = await uploadFile({file}, 'avatar')
    return userApi.saveAvatar(key)
}

// 查询授权角色
export function getAuthRole(userId: string): Promise<R<UserAuthRoleResult>> {
    return query<R<UserAuthRoleResult>>('/system/user/authRole', {userId})
}

// 保存授权角色
export function updateAuthRole(data: SysUserRoles): Promise<R<void>> {
    return post<R<void>>('/system/user/assignRole', data)
}
