import {uploadFile} from '@/api/common'
import request from '@/utils/request'
import {parseStrEmpty} from "@/utils/ruoyi"
import type {
    R,
    SysUser,
    SysUserRoles,
    TableDataInfo,
    TreeSelect,
    UserAuthRoleResult,
    UserFormDataResult,
    UserProfileResult,
    UserQueryParams
} from '@/types'

// 查询用户列表
export function listUser(query: UserQueryParams): Promise<TableDataInfo<SysUser>> {
    return request({
        url: '/system/user/list',
        method: 'get',
        params: query
    })
}

// 查询用户详细
export function getUser(userId?: string): Promise<R<UserFormDataResult>> {
    return request({
        url: '/system/user/' + parseStrEmpty(userId),
        method: 'get'
    })
}

// 新增用户
export function addUser(data: SysUser): Promise<R> {
    const {deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark, password} = data
    return request({
        url: '/system/user',
        method: 'post',
        data: {deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark, password}
    })
}

// 修改用户
export function updateUser(data: SysUser): Promise<R> {
    const {userId, deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark} = data
    return request({
        url: '/system/user',
        method: 'put',
        data: {userId, deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark}
    })
}

// 删除用户
export function delUser(userId: string | string[]): Promise<R> {
    return request({
        url: '/system/user/' + userId,
        method: 'delete'
    })
}

// 用户密码重置
export function resetUserPwd(userId: string, password: string): Promise<R> {
    const data = {
        userId,
        password
    }
    return request({
        url: '/system/user/resetPwd',
        method: 'put',
        data: data
    })
}

// 用户状态修改
export function changeUserStatus(userId: string, status: string): Promise<R> {
    const data = {
        userId,
        status
    }
    return request({
        url: '/system/user/changeStatus',
        method: 'put',
        data: data
    })
}

// 查询用户个人信息
export function getUserProfile(): Promise<R<UserProfileResult>> {
    return request({
        url: '/system/user/profile',
        method: 'get'
    })
}

// 修改用户个人信息
export function updateUserProfile(data: Pick<SysUser, 'nickName' | 'phonenumber' | 'email' | 'sex'>): Promise<R<void>> {
    return request({
        url: '/system/user/profile',
        method: 'put',
        data: data
    })
}

// 用户密码重置
export function updateUserPwd(oldPassword: string, newPassword: string): Promise<R> {
    const data = {
        oldPassword,
        newPassword
    }
    return request({
        url: '/system/user/profile/updatePwd',
        method: 'put',
        data: data
    })
}

// 用户头像上传
export async function uploadAvatar(blob: Blob): Promise<R<{url: string}>> {
    const file = new File([blob], 'avatar.png', {type: 'image/png'})
    const {key} = await uploadFile({file}, 'avatar')
    return request({
        url: '/system/user/profile/avatar',
        method: 'post',
        data: {key}
    })
}

// 查询授权角色
export function getAuthRole(userId: string): Promise<R<UserAuthRoleResult>> {
    return request({
        url: '/system/user/authRole/' + userId,
        method: 'get'
    })
}

// 保存授权角色
export function updateAuthRole(data: SysUserRoles): Promise<R> {
    return request({
        url: '/system/user/authRole',
        method: 'put',
        params: data
    })
}

// 查询部门下拉树结构
export function deptTreeSelect(): Promise<R<TreeSelect[]>> {
    return request({
        url: '/system/user/deptTree',
        method: 'get'
    })
}
