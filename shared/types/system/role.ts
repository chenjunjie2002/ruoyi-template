import type {BaseEntity, BasePageDto, TreeSelect} from '../common'

/** 角色分页查询参数 */
export interface RoleQueryParams extends BasePageDto {
    /** 角色名称 */
    roleName?: string
    /** 角色权限 */
    roleKey?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: string
    /** 创建时间 */
    beginTime?: string
    /** 创建时间上限 */
    endTime?: string
    /** 角色编号 */
    roleId?: string
    /** 精确匹配角色编号 */
    filterRoleId?: string
    /** 角色显示顺序 */
    filterRoleSort?: string | number
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /**
     * 数据范围，1 全部，2 自定义，3 本部门，4 本部门及下级，5 仅本人
     *
     * @see [schema.options.dataScope](../../table-filters.ts)
     * @see [DataScopeType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DataScopeType.java)
     */
    filterDataScope?: string
    /**
     * 菜单勾选是否父子联动，0 否，1 是
     *
     * @see [schema.options.strict](../../table-filters.ts)
     * @see [BinaryFlag.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BinaryFlag.java)
     */
    filterMenuCheckStrictly?: string
    /**
     * 部门勾选是否父子联动，0 否，1 是
     *
     * @see [schema.options.strict](../../table-filters.ts)
     * @see [BinaryFlag.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BinaryFlag.java)
     */
    filterDeptCheckStrictly?: string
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

/** 批量授权用户参数 */
export interface AuthUserSelectParams {
    /** 角色编号 */
    roleId: string
    /** 选中的用户编号列表 */
    userIds: string[]
}

/** 用户和角色关联信息 */
export interface SysUserRole {
    /** 用户编号 */
    userId: string
    /** 角色编号 */
    roleId: string
}

/** 用户和多角色关联信息 */
export interface SysUserRoles {
    /** 用户编号 */
    userId: string
    /** 打开授权页面时读取的用户版本号 */
    version: number
    /** 角色编号组 */
    roleIds: string[]
}


/** 角色信息 */
export type SysRole = BaseEntity & {
    /**
     * 是否为内置管理员角色
     *
     * @see [adminRoleId](../../ui-fields.ts)
     */
    admin?: boolean
    /** 角色编号 */
    roleId?: string
    /** 角色名称 */
    roleName?: string
    /** 角色的权限字符 */
    roleKey?: string
    /** 角色排序  */
    roleSort?: number
    /**
     * 数据范围，1 全部，2 自定义，3 本部门，4 本部门及下级，5 仅本人
     *
     * @see [schema.options.dataScope](../../table-filters.ts)
     * @see [DataScopeType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DataScopeType.java)
     */
    dataScope?: '1' | '2' | '3' | '4' | '5'
    /**
     * 勾选菜单节点时是否联动父子节点
     *
     * @see [schema.options.strict](../../table-filters.ts)
     */
    menuCheckStrictly?: boolean
    /**
     * 勾选部门节点时是否联动父子节点
     *
     * @see [schema.options.strict](../../table-filters.ts)
     */
    deptCheckStrictly?: boolean
    /** 当前角色获授权的菜单编号列表 */
    menuIds?: string[]
    /** 自定义数据权限所选的部门编号列表 */
    deptIds?: string[]
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: '0' | '1'
}

/** 角色部门树响应 */
export interface RoleDeptTreeResult {
    /** 选中部门ID */
    checkedKeys: string[]
    /** 部门树列表 */
    depts: TreeSelect[]
}
