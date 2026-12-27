import type {SysRole} from './role'
import type {SysDept} from './dept'
import type {SysPost} from './post'
import type {BaseEntity, BasePageDto} from '../common'

/** 用户分页查询参数 */
export interface UserQueryParams extends BasePageDto {
    /** 用户名称 */
    userName?: string
    /** 手机号码 */
    phonenumber?: string
    /** 状态（0正常 1停用） */
    status?: '0' | '1'
    /** 部门编号 */
    deptId?: string
    /** 创建时间 */
    beginTime?: string
    endTime?: string
    userId?: string
    filterUserId?: string
    filterNickName?: string
    filterDeptId?: string
    beginCreateTime?: string
    endCreateTime?: string
    filterUserType?: string
    filterEmail?: string
    filterSex?: string
    filterAvatar?: string
    filterPasswordSet?: string
    filterLoginIp?: string
    beginLoginDate?: string
    endLoginDate?: string
    beginPwdUpdateDate?: string
    endPwdUpdateDate?: string
    filterCreateBy?: string
    filterUpdateBy?: string
    beginUpdateTime?: string
    endUpdateTime?: string
    filterRemark?: string
}

/** 角色授权用户分页查询参数 */
export interface AuthUserQueryParams extends Omit<UserQueryParams, 'deptId' | 'userId'> {
    /** 角色编号 */
    roleId?: string
}

/** 用户信息 */
export type SysUser = BaseEntity & {
    admin?: boolean
    userType?: string
    loginIp?: string
    loginDate?: string
    pwdUpdateDate?: string
    /** 用户ID */
    userId?: string
    /** 部门ID */
    deptId?: string
    /** 用户账号 */
    userName?: string
    /** 用户昵称 */
    nickName?: string
    /** 用户邮箱 */
    email?: string
    /** 手机号码 */
    phonenumber?: string
    /** 用户性别（0男 1女 2未知） */
    sex?: '0' | '1' | '2'
    /** 用户头像 */
    avatar?: string
    /** 密码 */
    password?: string
    /** 账号状态（0正常 1停用） */
    status?: '0' | '1'
    /** 部门对象 */
    dept?: SysDept
    /** 角色对象 */
    roles?: SysRole[]
    /** 角色组 */
    roleIds?: string[]
    /** 岗位组 */
    postIds?: string[]
}

/** 用户详情查询响应 */
export interface UserFormDataResult {
    /** 用户信息 */
    user?: SysUser
    /** 用户的岗位ID列表 */
    postIds?: string[]
    /** 用户的角色ID列表 */
    roleIds?: string[]
    /** 所有角色列表 */
    roles: (SysRole & Required<Pick<SysRole, 'roleId' | 'roleName' | 'status'>>)[]
    /** 所有岗位列表 */
    posts: (SysPost & Required<Pick<SysPost, 'postId' | 'postName' | 'status'>>)[]
}

/** 用户个人资料响应 */
export type ProfileUser = SysUser & Required<Pick<SysUser,
    'version' | 'nickName' | 'phonenumber' | 'email' | 'sex' | 'userName' | 'createTime' | 'avatar'>>

export type ProfileEdit = Pick<SysUser, 'nickName' | 'phonenumber' | 'email'> & {
    sex?: SysUser['sex'] | ''
    version: number
}

export interface UserProfileResult {
    user: ProfileUser
    /** 角色分组 */
    roleGroup: string
    /** 岗位分组 */
    postGroup: string
}

/** 用户授权角色响应 */
export interface UserAuthRoleResult {
    /** 用户信息 */
    user: SysUser
    /** 角色列表 */
    roles: (SysRole & {flag: boolean})[]
}
