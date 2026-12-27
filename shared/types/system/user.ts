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
    /**
     * 账号状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [UserStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserStatus.java)
     */
    status?: '0' | '1'
    /** 查询该部门及下级部门的用户 */
    deptId?: string
    /** 创建时间 */
    beginTime?: string
    /** 创建时间上限 */
    endTime?: string
    /** 用户编号 */
    userId?: string
    /** 精确匹配用户编号 */
    filterUserId?: string
    /** 用户昵称关键字 */
    filterNickName?: string
    /** 精确匹配所属部门编号 */
    filterDeptId?: string
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /**
     * 用户类型代码，00 表示系统用户
     *
     * @see [schema.options.userType](../../table-filters.ts)
     * @see [UserType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserType.java)
     */
    filterUserType?: string
    /** 邮箱关键字 */
    filterEmail?: string
    /**
     * 性别代码，0 男，1 女，2 未知
     *
     * @see [UserSex.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserSex.java)
     */
    filterSex?: string
    /** 头像地址关键字 */
    filterAvatar?: string
    /**
     * 是否已设置密码，0 未设置，1 已设置
     *
     * @see [schema.options.passwordSet](../../table-filters.ts)
     * @see [BinaryFlag.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BinaryFlag.java)
     */
    filterPasswordSet?: string
    /** 最近登录 IP 关键字 */
    filterLoginIp?: string
    /** 最近登录时间下限 */
    beginLoginDate?: string
    /** 最近登录时间上限 */
    endLoginDate?: string
    /** 密码更新时间下限 */
    beginPwdUpdateDate?: string
    /** 密码更新时间上限 */
    endPwdUpdateDate?: string
    /** 创建人账号关键字 */
    filterCreateBy?: string
    /** 更新人账号关键字 */
    filterUpdateBy?: string
    /** 更新时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginUpdateTime?: string
    /** 更新时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endUpdateTime?: string
    /** 备注关键字 */
    filterRemark?: string
}

/** 角色授权用户分页查询参数 */
export interface AuthUserQueryParams extends Omit<UserQueryParams, 'deptId' | 'userId'> {
    /** 角色编号 */
    roleId?: string
}

/** 用户信息 */
export type SysUser = BaseEntity & {
    /**
     * 是否为内置管理员账号
     *
     * @see [adminUserId](../../ui-fields.ts)
     */
    admin?: boolean
    /**
     * 用户类型，00 表示系统用户
     *
     * @see [schema.options.userType](../../table-filters.ts)
     * @see [UserType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserType.java)
     */
    userType?: string
    /** 最近一次登录 IP */
    loginIp?: string
    /** 最近一次登录时间 */
    loginDate?: string
    /** 最近一次修改密码的时间 */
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
    /**
     * 性别，0 男，1 女，2 未知
     *
     * @see [UserSex.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserSex.java)
     */
    sex?: '0' | '1' | '2'
    /** 用户头像 */
    avatar?: string
    /** 新增账号时填写的初始密码，用户查询不回显 */
    password?: string
    /**
     * 账号状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [UserStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserStatus.java)
     */
    status?: '0' | '1'
    /** 部门对象 */
    dept?: SysDept
    /** 与用户关联的角色信息 */
    roles?: SysRole[]
    /** 用户的完整角色编号列表，编辑时替换原有授权 */
    roleIds?: string[]
    /** 用户的完整岗位编号列表，编辑时替换原有关联 */
    postIds?: string[]
}

/** 用户详情查询响应 */
export interface UserFormDataResult {
    /** 待编辑用户，新增时没有此项 */
    user?: SysUser
    /** 用户的岗位ID列表 */
    postIds?: string[]
    /** 用户的角色ID列表 */
    roleIds?: string[]
    /** 当前可选的角色列表 */
    roles: (SysRole & Required<Pick<SysRole, 'roleId' | 'roleName' | 'status'>>)[]
    /** 当前可选的岗位列表 */
    posts: (SysPost & Required<Pick<SysPost, 'postId' | 'postName' | 'status'>>)[]
}

/** 用户个人资料响应 */
export type ProfileUser = SysUser & Required<Pick<SysUser,
    'version' | 'nickName' | 'phonenumber' | 'email' | 'sex' | 'userName' | 'createTime' | 'avatar'>>

/** 当前用户可修改的个人资料及原版本号。 */
export type ProfileEdit = Pick<SysUser, 'nickName' | 'phonenumber' | 'email'> & {
    /**
     * 性别，0 男，1 女，2 未知，表单允许空字符串
     *
     * @see [UserSex.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserSex.java)
     */
    sex?: SysUser['sex'] | ''
    /** 读取记录时返回的版本号，更新时原样提交 */
    version: number
}

/** 当前用户的个人资料及所属角色、岗位。 */
export interface UserProfileResult {
    /** 已登录用户的个人资料 */
    user: ProfileUser
    /** 所属角色的名称文本 */
    roleGroup: string
    /** 所属岗位的名称文本 */
    postGroup: string
}

/** 用户授权角色响应 */
export interface UserAuthRoleResult {
    /** 用户信息 */
    user: SysUser
    /** 角色列表，flag 表示该用户是否已获授权 */
    roles: (SysRole & {
        /** 当前用户是否已拥有该角色 */
        flag: boolean
    })[]
}
