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

export function updateUserPwd(oldPassword: string, newPassword: string) {
    return request({url: '/system/user/profile/updatePwd', data: {oldPassword, newPassword}})
}

export function getUserProfile() {
    return request<{user: ProfileUser; roleGroup: string; postGroup: string}>({url: '/system/user/profile/detail'})
}

export function updateUserProfile(data: ProfileEdit) {
    return request({url: '/system/user/profile/edit', data})
}

export async function uploadAvatar(filePath: string) {
    const {key} = await uploadFile(filePath, 'avatar.png', true)
    return request<{url: string}>({url: '/system/user/profile/avatar', data: {key}})
}
