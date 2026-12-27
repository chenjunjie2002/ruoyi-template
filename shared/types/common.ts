/** 普通 JSON 响应，data 的结构由接口返回的类型参数决定。 */
export interface R<T> {
    /**
     * 业务状态码，仅数字 200 表示成功
     *
     * @see [SUCCESS_CODE](../error-code.ts)
     * @see [ErrorCodeEnums.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ErrorCodeEnums.java)
     */
    code: number
    /** 服务端提示，失败时可用于说明原因 */
    msg: string
    /** 普通业务数据，无回显的写操作返回空值 */
    data: T
}

/** 分页请求，页码从 1 开始。 */
export interface BasePageDto {
    /** 请求页码，默认 1 */
    pageNum: number
    /** 每页条数，默认 10，常规分页上限 1000，文件和变更日志上限 100 */
    pageSize: number
}

/** 分页响应，行数据与分页统计、业务码和提示均在顶层。 */
export interface PageRes<T> extends BasePageDto {
    /** 满足条件的总记录数 */
    total: number
    /** 总页数 */
    pages: number
    /** 当前页的业务记录数组 */
    data: T[]
    /**
     * 业务状态码，仅数字 200 表示成功
     *
     * @see [SUCCESS_CODE](../error-code.ts)
     * @see [ErrorCodeEnums.value](../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ErrorCodeEnums.java)
     */
    code: number
    /** 分页查询提示 */
    message: string
}

/** 业务记录共用的版本及维护信息。 */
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

/** 部门或菜单选择树节点。 */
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
