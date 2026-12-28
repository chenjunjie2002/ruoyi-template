import type {HttpClient} from '../client'
import type {
    SysUserRoles,
    UserAuthRoleResult,
    R,
    PageRes,
    TreeSelect,
    UserQueryParams,
    SysUser,
    UserFormDataResult,
    ProfileEdit,
    UserProfileResult
} from '../../types'

/** 用户管理和个人资料的跨端调用接口。 */
export interface UserApi {
    /**
     * 分页查询用户。 `POST /system/user/list`
     * 在当前账号的数据范围内筛选。deptId 包含下级部门，filterDeptId 只匹配指定部门。
     *
     * @param filters - 用户筛选条件和分页参数
     * @returns 用户列表及分页信息
     */
    listUser(filters: UserQueryParams): Promise<PageRes<SysUser>>
    /**
     * 获取用户表单数据。 `POST /system/user/detail`
     * 编辑时同时返回用户资料和已选的岗位、角色编号。
     *
     * @param userId - 用户编号，省略时仅加载新增表单的选项
     * @returns 岗位与角色选项，以及编辑时的用户资料和已选编号
     */
    getUser(userId?: string): Promise<R<UserFormDataResult>>
    /**
     * 新增用户。 `POST /system/user/add`
     * 创建账号并保存角色、岗位关联。
     *
     * @param data - 账号、初始密码、用户资料及关联编号
     * @returns 用户创建结果，data 为空
     */
    addUser(data: SysUser): Promise<R<void>>
    /**
     * 修改用户。 `POST /system/user/edit`
     * 会替换岗位和角色关联。修改密码和头像请使用对应的专用接口。
     *
     * @param data - 用户编号、版本号、可编辑资料及完整的角色和岗位编号列表
     * @returns 用户修改结果，data 为空
     */
    updateUser(data: SysUser): Promise<R<void>>
    /**
     * 删除用户。 `POST /system/user/remove`
     * 校验操作权限和数据范围后，移除用户及其角色、岗位关联。
     *
     * @param userId - 单个用户编号或编号列表
     * @returns 用户删除结果，data 为空
     */
    delUser(userId: string | string[]): Promise<R<void>>
    /**
     * 获取个人资料。 `POST /system/user/profile/detail`
     * 按当前会话读取账号资料及其关联的角色和岗位。
     *
     * @returns 个人资料、角色名称和岗位名称
     */
    getUserProfile(): Promise<R<UserProfileResult>>
    /**
     * 修改个人资料。 `POST /system/user/profile/edit`
     * 按版本校验并保存资料，同步更新当前会话。
     *
     * @param data - 昵称、联系方式、性别和用户版本号
     * @returns 资料修改结果，data 为空
     */
    updateUserProfile(data: ProfileEdit): Promise<R<void>>
    /**
     * 修改本人密码。 `POST /system/user/profile/updatePwd`
     * 校验原密码，新密码必须与原密码不同。
     *
     * @param oldPassword - 当前登录密码
     * @param newPassword - 与原密码不同的新密码
     * @returns 密码修改结果，data 为空
     */
    updateUserPwd(oldPassword: string, newPassword: string): Promise<R<void>>
    /**
     * 查询用户管理部门树。 `POST /system/user/deptTree`
     * 按当前账号权限获取部门选择树。
     *
     * @returns 带禁用标记的部门树
     */
    deptTreeSelect(): Promise<R<TreeSelect[]>>
    /**
     * 更新个人头像。 `POST /system/user/profile/avatar`
     * 先按 avatar 来源上传 PNG，再提交属于当前用户的对象键。
     *
     * @param key - 上传成功后返回的头像对象键 key
     * @returns 保存后的头像访问地址
     */
    saveAvatar(key: string): Promise<R<{
        /** 当前用户更新后的头像访问地址 */
        url: string
    }>>
    /**
     * 重置用户密码。 `POST /system/user/resetPwd`
     * 管理员为指定用户设置新密码，无需提供原密码。
     *
     * @param userId - 用户编号
     * @param password - 管理员指定的新密码
     * @returns 密码重置结果，data 为空
     */
    resetUserPwd(userId: string, password: string): Promise<R<void>>
    /**
     * 启用或停用用户。 `POST /system/user/changeStatus`
     * 按用户版本更新账号状态。
     *
     * @param userId - 用户编号
     * @param status - 目标状态，0 启用，1 停用
     * @param version - 列表或详情中的用户版本号
     * @returns 账号状态更新结果，data 为空
     */
    changeUserStatus(userId: string, status: string, version: number): Promise<R<void>>
    /**
     * 查询用户角色授权。 `POST /system/user/authRole`
     * 以角色的 flag 判断该用户是否已获授权。
     *
     * @param userId - 待授权的用户编号
     * @returns 用户资料及带授权标记的角色列表
     */
    getAuthRole(userId: string): Promise<R<UserAuthRoleResult>>
    /**
     * 分配用户角色。 `POST /system/user/assignRole`
     * 按用户版本替换全部角色关联，提交空列表可清空授权。
     *
     * @param data - 用户编号、用户版本号和完整的角色编号列表
     * @returns 角色分配结果，data 为空
     */
    updateAuthRole(data: SysUserRoles): Promise<R<void>>
}

/**
 * 将用户管理和个人资料接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的用户管理和个人资料接口
 */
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

        // 修改当前用户密码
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
        },

        resetUserPwd(userId: string, password: string): Promise<R<void>> {
            const data: { userId: string; password: string } = {
                userId,
                password
            }
            return http.post<R<void>>('/system/user/resetPwd', data)
        },

        changeUserStatus(userId: string, status: string, version: number): Promise<R<void>> {
            const data: { userId: string; status: string; version: number } = {
                userId,
                status,
                version
            }
            return http.post<R<void>>('/system/user/changeStatus', data)
        },

        getAuthRole(userId: string): Promise<R<UserAuthRoleResult>> {
            return http.query<R<UserAuthRoleResult>>('/system/user/authRole', {userId})
        },

        updateAuthRole(data: SysUserRoles): Promise<R<void>> {
            return http.post<R<void>>('/system/user/assignRole', data)
        }
    }
}
