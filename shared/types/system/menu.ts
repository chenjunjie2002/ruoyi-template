import type {BaseEntity, TreeSelect} from '../common'

/** 菜单查询参数 */
export interface MenuQueryParams {
    /** 菜单名称 */
    menuName?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: string
    /**
     * 显示状态，0 显示，1 隐藏
     *
     * @see [MenuVisibility.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuVisibility.java)
     */
    visible?: string
    /** 精确匹配菜单编号 */
    filterMenuId?: string
    /**
     * 菜单节点类型，M 目录，C 菜单，F 按钮
     *
     * @see [menuType](../../ui-fields.ts)
     * @see [MenuType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuType.java)
     */
    filterMenuType?: string
    /** 显示顺序 */
    filterOrderNum?: string | number
    /** 权限标识关键字 */
    filterPerms?: string
    /** 页面组件路径关键字 */
    filterComponent?: string
    /** 精确匹配上级编号 */
    filterParentId?: string
    /** 路由地址关键字 */
    filterPath?: string
    /** 路由参数关键字 */
    filterQuery?: string
    /** 路由名称关键字 */
    filterRouteName?: string
    /**
     * 是否外链，0 是，1 否
     *
     * @see [menuSwitch](../../ui-fields.ts)
     * @see [MenuFrame.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuFrame.java)
     */
    filterIsFrame?: string
    /**
     * 是否缓存页面，0 缓存，1 不缓存
     *
     * @see [menuSwitch](../../ui-fields.ts)
     * @see [MenuCache.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuCache.java)
     */
    filterIsCache?: string
    /** 图标名称关键字 */
    filterIcon?: string
    /** 创建人账号关键字 */
    filterCreateBy?: string
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /** 更新人账号关键字 */
    filterUpdateBy?: string
    /** 更新时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginUpdateTime?: string
    /** 更新时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endUpdateTime?: string
    /** 备注关键字 */
    filterRemark?: string
}

/** 菜单信息 */
export type SysMenu = BaseEntity & {
    /** 菜单编号 */
    menuId?: string
    /** 父菜单ID */
    parentId?: string
    /** 菜单名称 */
    menuName?: string
    /** 显示顺序 */
    orderNum?: number
    /** 路由地址 */
    path?: string
    /** 组件路径 */
    component?: string
    /** 路由参数，非空时须为 JSON 对象字符串 */
    query?: string
    /** 路由名称 */
    routeName?: string
    /** 权限字符串 */
    perms?: string
    /** 菜单图标 */
    icon?: string
    /**
     * 是否外链，0 是，1 否
     *
     * @see [menuSwitch](../../ui-fields.ts)
     * @see [MenuFrame.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuFrame.java)
     */
    isFrame?: '0' | '1'
    /**
     * 是否缓存页面，0 缓存，1 不缓存
     *
     * @see [menuSwitch](../../ui-fields.ts)
     * @see [MenuCache.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuCache.java)
     */
    isCache?: '0' | '1'
    /**
     * 菜单节点类型，M 目录，C 菜单，F 按钮
     *
     * @see [menuType](../../ui-fields.ts)
     * @see [MenuType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuType.java)
     */
    menuType?: 'M' | 'C' | 'F'
    /**
     * 显示状态，0 显示，1 隐藏
     *
     * @see [MenuVisibility.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuVisibility.java)
     */
    visible?: '0' | '1'
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: '0' | '1'
    /** 子菜单 */
    children?: SysMenu[]
}

/** 包含节点标识、父级和类型的菜单列表记录。 */
export type Menu = SysMenu & Required<Pick<SysMenu, 'menuId' | 'menuName' | 'parentId' | 'menuType'>>

/** 菜单批量排序参数，三个数组的相同下标对应同一菜单。 */
export interface MenuSortParams {
    /** 菜单编号列表 */
    menuIds: string[]
    /** 按编号数组顺序提交的新排序值，使用非负整数字符串 */
    orderNums: string[]
    /** 与编号数组逐项对应的原版本号 */
    versions: number[]
}

/** 角色授权页的菜单树和选中节点。 */
export interface RoleMenuTreeselectResult {
    /** 已选中的菜单ID列表 */
    checkedKeys: string[]
    /** 菜单树形结构 */
    menus: TreeSelect[]
}
