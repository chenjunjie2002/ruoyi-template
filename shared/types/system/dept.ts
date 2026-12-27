import type {BaseEntity} from '../common'

/** 部门查询参数 */
export interface DeptQueryParams {
    /** 部门名称 */
    deptName?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: string
    /** 部门编号 */
    deptId?: string
    /** 上级部门编号 */
    parentId?: string
    /** 精确匹配部门编号 */
    filterDeptId?: string
    /** 显示顺序 */
    filterOrderNum?: string | number
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /** 精确匹配上级编号 */
    filterParentId?: string
    /** 祖级编号路径筛选条件 */
    filterAncestors?: string
    /** 负责人姓名关键字 */
    filterLeader?: string
    /** 部门联系电话关键字 */
    filterPhone?: string
    /** 邮箱关键字 */
    filterEmail?: string
    /** 创建人账号关键字 */
    filterCreateBy?: string
    /** 更新人账号关键字 */
    filterUpdateBy?: string
    /** 更新时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginUpdateTime?: string
    /** 更新时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endUpdateTime?: string
}

/** 保存部门排序参数 */
export interface DeptSortParams {
    /** 部门编号列表 */
    deptIds: string[]
    /** 按编号数组顺序提交的新排序值，使用非负整数字符串 */
    orderNums: string[]
    /** 与编号数组逐项对应的原版本号 */
    versions: number[]
}

/** 部门信息 */
export type SysDept = BaseEntity & {
    /** 部门编号 */
    deptId?: string
    /** 父部门ID */
    parentId?: string
    /** 按层级排列的祖级部门编号，以逗号分隔 */
    ancestors?: string
    /** 部门名称 */
    deptName?: string
    /** 显示顺序 */
    orderNum?: number
    /** 负责人 */
    leader?: string
    /** 联系电话 */
    phone?: string
    /** 邮箱 */
    email?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: '0' | '1'
    /** 子部门 */
    children?: SysDept[]
}

/** 包含编号、上级、名称和状态的部门列表记录。 */
export type Department = SysDept & Required<Pick<SysDept, 'deptId' | 'deptName' | 'parentId' | 'status'>>
