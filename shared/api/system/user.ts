import type {HttpClient} from '../client'
import type {
    R,
    PageRes,
    TreeSelect,
    UserQueryParams,
    SysUser,
    UserFormDataResult,
    ProfileEdit,
    UserProfileResult
} from '../../types'

export interface UserApi {
    listUser(filters: UserQueryParams): Promise<PageRes<SysUser>>
    getUser(userId?: string): Promise<R<UserFormDataResult>>
    addUser(data: SysUser): Promise<R<void>>
    updateUser(data: SysUser): Promise<R<void>>
    delUser(userId: string | string[]): Promise<R<void>>
    getUserProfile(): Promise<R<UserProfileResult>>
    updateUserProfile(data: ProfileEdit): Promise<R<void>>
    updateUserPwd(oldPassword: string, newPassword: string): Promise<R<void>>
    deptTreeSelect(): Promise<R<TreeSelect[]>>
    saveAvatar(key: string): Promise<R<{url: string}>>
}

export function createUserApi(http: HttpClient): UserApi {
    return {
        // 查询用户列表
        listUser(filters: UserQueryParams): Promise<PageRes<SysUser>> {
            return http.query<PageRes<SysUser>>('/system/user/list', filters)
        },

        // 查询用户详细
        getUser(userId?: string): Promise<R<UserFormDataResult>> {
            return http.query<R<UserFormDataResult>>('/system/user/detail', userId ? {userId} : {})
        },

        // 新增用户
        addUser(data: SysUser): Promise<R<void>> {
            const {deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark, password}: typeof data = data
            return http.post<R<void>>('/system/user/add', {
                deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark, password
            })
        },

        // 修改用户
        updateUser(data: SysUser): Promise<R<void>> {
            const {version, userId, deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds, remark}: typeof data = data
            return http.post<R<void>>('/system/user/edit', {
                version, userId, deptId, userName, nickName, email, phonenumber, sex, status, roleIds, postIds,
                remark
            })
        },

        // 删除用户
        delUser(userId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/user/remove', {userIds: Array.isArray(userId) ? userId : [userId]})
        },

        // 查询用户个人信息
        getUserProfile(): Promise<R<UserProfileResult>> {
            return http.query<R<UserProfileResult>>('/system/user/profile/detail')
        },

        // 修改用户个人信息
        updateUserProfile(data: ProfileEdit): Promise<R<void>> {
            const {nickName, phonenumber, email, sex, version}: ProfileEdit = data
            return http.post<R<void>>('/system/user/profile/edit', {nickName, phonenumber, email, sex, version})
        },

        // 用户密码重置
        updateUserPwd(oldPassword: string, newPassword: string): Promise<R<void>> {
            const data: { oldPassword: string; newPassword: string } = {
                oldPassword,
                newPassword
            }
            return http.post<R<void>>('/system/user/profile/updatePwd', data)
        },

        // 查询部门下拉树结构
        deptTreeSelect(): Promise<R<TreeSelect[]>> {
            return http.query<R<TreeSelect[]>>('/system/user/deptTree')
        },

        saveAvatar(key: string): Promise<R<{url: string}>> {
            return http.post<R<{url: string}>>('/system/user/profile/avatar', {key})
        }
    }
}
