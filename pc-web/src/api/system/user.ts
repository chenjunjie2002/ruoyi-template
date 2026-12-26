import {uploadFile} from '@/api/common'
import {post, query} from '@/utils/request'
import type {
    PageRes,
    R,
    SysUser,
    SysUserRoles,
    TreeSelect,
    UserAuthRoleResult,
    UserFormDataResult,
    UserProfileResult,
    UserQueryParams
} from '@/types'

// 查询用户列表
export function listUser(filters: UserQueryParams): Promise<PageRes<SysUser>> {
    return query('/system/user/list', filters)
}

// 查询用户详细
export function getUser(userId?: string): Promise<R<UserFormDataResult>> {
    return query('/system/user/detail', {userId})
}

// 新增用户
export function addUser(data: SysUser): Promise<R> {
    const {deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark, password} = data
    return post('/system/user/add', {
        deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark, password
    })
}

// 修改用户
export function updateUser(data: SysUser): Promise<R> {
    const {
        version,
        userId,
        deptId,
        userName,
        nickName,
        email,
        phonenumber,
        sex,
        status,
        roleIds,
        postIds,
        remark
    } = data
    return post('/system/user/edit', {
        version, userId, deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds,
        remark
    })
}

// 删除用户
export function delUser(userId: string | string[]): Promise<R> {
    return post('/system/user/remove', {userIds: Array.isArray(userId) ? userId : [userId]})
}

// 用户密码重置
export function resetUserPwd(userId: string, password: string): Promise<R> {
    const data = {
        userId,
        password
    }
    return post('/system/user/resetPwd', data)
}

// 用户状态修改
export function changeUserStatus(userId: string, status: string, version: number): Promise<R> {
    const data = {
        userId,
        status,
        version
    }
    return post('/system/user/changeStatus', data)
}

// 查询用户个人信息
export function getUserProfile(): Promise<R<UserProfileResult>> {
    return query('/system/user/profile/detail')
}

// 修改用户个人信息
export function updateUserProfile(data: Pick<SysUser, 'nickName' | 'phonenumber' | 'email' | 'sex'>): Promise<R<void>> {
    return post('/system/user/profile/edit', data)
}

// 用户密码重置
export function updateUserPwd(oldPassword: string, newPassword: string): Promise<R> {
    const data = {
        oldPassword,
        newPassword
    }
    return post('/system/user/profile/updatePwd', data)
}

// 用户头像上传
export async function uploadAvatar(blob: Blob): Promise<R<{ url: string }>> {
    const file = new File([blob], 'avatar.png', {type: 'image/png'})
    const {key} = await uploadFile({file}, 'avatar')
    return post('/system/user/profile/avatar', {key})
}

// 查询授权角色
export function getAuthRole(userId: string): Promise<R<UserAuthRoleResult>> {
    return query('/system/user/authRole', {userId})
}

// 保存授权角色
export function updateAuthRole(data: SysUserRoles): Promise<R> {
    return post('/system/user/assignRole', data)
}

// 查询部门下拉树结构
export function deptTreeSelect(): Promise<R<TreeSelect[]>> {
    return query('/system/user/deptTree')
}
