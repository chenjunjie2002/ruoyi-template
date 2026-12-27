/** API 通用响应类型 */
export interface R<T> {
    /** 状态码 */
    code: number
    /** 返回内容 */
    msg: string
    /** 数据对象 */
    data: T
}

export interface BasePageDto {
    pageNum: number
    pageSize: number
}

export interface PageRes<T> extends BasePageDto {
    total: number
    pages: number
    data: T[]
    code: number
    message: string
}

/** Entity基类 */
export type BaseEntity = {
    /** 编辑时提交读取记录时的版本 */
    version?: number
    /** 创建者 */
    createBy?: string
    /** 创建时间 */
    createTime?: string
    /** 更新者 */
    updateBy?: string
    /** 更新时间 */
    updateTime?: string
    /** 备注 */
    remark?: string
}

/** Treeselect树结构类型 */
export interface TreeSelect {
    /** 节点ID */
    id: string
    /** 节点名称 */
    label: string
    /** 节点禁用 */
    disabled: boolean
    /** 子节点 */
    children: TreeSelect[]
}
