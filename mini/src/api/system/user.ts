import type {R} from '@/utils/request'
import {uploadFile} from '@/api/common'
import request from '@/utils/request'

interface ProfileEdit {
    version: number
    nickName: string
    phonenumber: string
    email: string
    sex: string
}

export interface ProfileUser extends ProfileEdit {
    userName: string
    createTime: string
    avatar: string
}

export interface UserProfile {
    user: ProfileUser
    roleGroup: string
    postGroup: string
}

export function updateUserPwd(oldPassword: string, newPassword: string): Promise<R<void>> {
    return request<void>({url: '/system/user/profile/updatePwd', data: {oldPassword, newPassword}})
}

export function getUserProfile(): Promise<R<UserProfile>> {
    return request<UserProfile>({url: '/system/user/profile/detail'})
}

export function updateUserProfile(data: ProfileEdit): Promise<R<void>> {
    return request<void>({url: '/system/user/profile/edit', data})
}

export async function uploadAvatar(filePath: string): Promise<R<{ url: string }>> {
    const {key}: { key: string; url: string } = await uploadFile(filePath, 'avatar.png', true)
    return request<{url: string}>({url: '/system/user/profile/avatar', data: {key}})
}
