import type {BaseEntity} from '../common'

/** 部门查询参数 */
export interface DeptQueryParams {
    /** 部门名称 */
    deptName?: string
    /** 状态 */
    status?: string
    deptId?: string
    parentId?: string
    filterDeptId?: string
    filterOrderNum?: string | number
    beginCreateTime?: string
    endCreateTime?: string
    filterParentId?: string
    filterAncestors?: string
    filterLeader?: string
    filterPhone?: string
    filterEmail?: string
    filterCreateBy?: string
    filterUpdateBy?: string
    beginUpdateTime?: string
    endUpdateTime?: string
}

/** 保存部门排序参数 */
export interface DeptSortParams {
    deptIds: string[]
    orderNums: string[]
    versions: number[]
}

/** 部门信息 */
export type SysDept = BaseEntity & {
    /** 部门编号 */
    deptId?: string
    /** 父部门ID */
    parentId?: string
    /** 祖级列表 */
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
    /** 状态（0正常 1停用） */
    status?: '0' | '1'
    /** 子部门 */
    children?: SysDept[]
}

export type Department = SysDept & Required<Pick<SysDept, 'deptId' | 'deptName' | 'parentId' | 'status'>>
