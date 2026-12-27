import {createUserApi, type UserApi} from '@shared/api/system/user'
import {apiClient, query, post} from '@/utils/request'
import type {R, UploadFileResult, SysUserRoles, UserAuthRoleResult} from '@/types'
import {uploadFile} from '@/api/common'

/** 绑定当前端请求层的用户管理及个人资料接口。 */
const userApi: UserApi = createUserApi(apiClient())
export const {
    listUser, getUser, addUser, updateUser, delUser, getUserProfile, updateUserProfile, updateUserPwd, deptTreeSelect
}: UserApi = userApi

/**
 * 重置用户密码。 `POST /system/user/resetPwd`
 * 管理员为指定用户设置新密码，无需提供原密码。
 *
 * @param userId - 用户编号
 * @param password - 管理员指定的新密码
 * @returns 密码重置结果，data 为空
 */
export function resetUserPwd(userId: string, password: string): Promise<R<void>> {
    const data: { userId: string; password: string } = {
        userId,
        password
    }
    return post<R<void>>('/system/user/resetPwd', data)
}

/**
 * 启用或停用用户。 `POST /system/user/changeStatus`
 * 按用户版本更新账号状态。
 *
 * @param userId - 用户编号
 * @param status - 目标状态，0 启用，1 停用
 * @param version - 列表或详情中的用户版本号
 * @returns 账号状态更新结果，data 为空
 */
export function changeUserStatus(userId: string, status: string, version: number): Promise<R<void>> {
    const data: { userId: string; status: string; version: number } = {
        userId,
        status,
        version
    }
    return post<R<void>>('/system/user/changeStatus', data)
}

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

/**
 * 查询用户角色授权。 `POST /system/user/authRole`
 * 以角色的 flag 判断该用户是否已获授权。
 *
 * @param userId - 待授权的用户编号
 * @returns 用户资料及带授权标记的角色列表
 */
export function getAuthRole(userId: string): Promise<R<UserAuthRoleResult>> {
    return query<R<UserAuthRoleResult>>('/system/user/authRole', {userId})
}

/**
 * 分配用户角色。 `POST /system/user/assignRole`
 * 按用户版本替换全部角色关联，提交空列表可清空授权。
 *
 * @param data - 用户编号、用户版本号和完整的角色编号列表
 * @returns 角色分配结果，data 为空
 */
export function updateAuthRole(data: SysUserRoles): Promise<R<void>> {
    return post<R<void>>('/system/user/assignRole', data)
}
