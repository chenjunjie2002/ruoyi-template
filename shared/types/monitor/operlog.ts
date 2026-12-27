import type {BaseEntity, BasePageDto} from '../common'
import type {operLogSources} from '../../table-filters'

/** 操作日志分页查询参数 */
export interface OperlogQueryParams extends BasePageDto {
    /**
     * 排序字段，可选 operName、costTime 或 operTime
     *
     * @see [OperLogSortField.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/OperLogSortField.java)
     */
    orderByColumn?: string
    /**
     * 排序方向，ascending 升序，descending 降序
     *
     * @see [LogSortDirection.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogSortDirection.java)
     */
    isAsc?: string
    /** 关联一次调用链的跟踪标识 */
    traceId?: string
    /**
     * 日志来源，CONTROLLER 表示接口，FEIGN 表示远程调用，XXL_JOB 表示定时任务
     *
     * @see {@link operLogSources}
     * @see [LogSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogSource.java)
     */
    logSource?: keyof typeof operLogSources
    /**
     * 是否允许清理该日志
     *
     * @see [operLogClearable](../../table-filters.ts)
     */
    clearable?: boolean
    /** 关联的变更事件编号 */
    changeEventId?: string
    /** 操作地址 */
    operIp?: string
    /** 系统模块 */
    title?: string
    /** 操作人员 */
    operName?: string
    /**
     * 操作类型，0 其他，1 新增，2 修改，3 删除，4 授权，5 导出，6 导入，7 强退，9 清空数据
     *
     * @see [BusinessType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BusinessType.java)
     */
    businessType?: number
    /**
     * 执行状态，0 正常，1 异常
     *
     * @see [BusinessStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BusinessStatus.java)
     */
    status?: string
    /** 操作时间下限 */
    beginTime?: string
    /** 操作时间上限 */
    endTime?: string
    /**
     * 批量筛选的操作类型编号，取值与 businessType 一致
     *
     * @see [BusinessType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BusinessType.java)
     */
    businessTypes?: number[]
    /** 精确匹配父操作编号 */
    filterParentOperId?: string
    /** 精确匹配前序操作编号 */
    filterPreviousOperId?: string
    /** 服务名称关键字 */
    filterServiceName?: string
    /** 请求头关键字 */
    filterRequestHeaders?: string
    /** 请求体关键字 */
    filterRequestBody?: string
    /** 响应头关键字 */
    filterResponseHeaders?: string
    /** HTTP 响应状态码 */
    filterHttpStatus?: string | number
    /**
     * 接口返回的业务码
     *
     * @see [SUCCESS_CODE](../../error-code.ts)
     * @see [ErrorCodeEnums.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ErrorCodeEnums.java)
     */
    filterBusinessCode?: string | number
    /** 精确匹配操作编号 */
    filterOperId?: string
    /** 操作时间下限 */
    beginOperTime?: string
    /** 操作时间上限 */
    endOperTime?: string
    /** 操作耗时，单位为毫秒 */
    filterCostTime?: string
    /** Java 方法名关键字 */
    filterMethod?: string
    /**
     * HTTP 请求方法，可选 GET、POST、PUT、DELETE、PATCH、HEAD、OPTIONS
     *
     * @see [schema.options.requestMethod](../../table-filters.ts)
     * @see [LogRequestMethod.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogRequestMethod.java)
     */
    filterRequestMethod?: string
    /**
     * 操作人类别，0 其他，1 后台，2 移动端，3 定时任务
     *
     * @see [operLogOperators](../../table-filters.ts)
     * @see [OperatorType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/OperatorType.java)
     */
    filterOperatorType?: string | number
    /** 部门名称关键字 */
    filterDeptName?: string
    /** 请求地址关键字 */
    filterOperUrl?: string
    /** 操作地点关键字 */
    filterOperLocation?: string
    /** 操作参数关键字 */
    filterOperParam?: string
    /** 响应内容关键字 */
    filterJsonResult?: string
    /** 异常信息关键字 */
    filterErrorMsg?: string
}

/** 操作日志信息 */
export type SysOperLog = BaseEntity & {
    /** 操作日志编号 */
    operId?: string
    /** 关联一次调用链的跟踪标识 */
    traceId?: string
    /** 上级操作编号 */
    parentOperId?: string
    /** 同一执行路径中的前序操作编号 */
    previousOperId?: string
    /**
     * 日志来源，CONTROLLER 表示接口，FEIGN 表示远程调用，XXL_JOB 表示定时任务
     *
     * @see {@link operLogSources}
     * @see [LogSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogSource.java)
     */
    logSource?: keyof typeof operLogSources
    /** 调用涉及的服务名称 */
    serviceName?: string
    /**
     * 是否允许清理该日志
     *
     * @see [operLogClearable](../../table-filters.ts)
     */
    clearable?: boolean
    /** HTTP 响应状态码 */
    httpStatus?: number
    /**
     * 接口返回的业务码
     *
     * @see [SUCCESS_CODE](../../error-code.ts)
     * @see [ErrorCodeEnums.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ErrorCodeEnums.java)
     */
    businessCode?: number
    /** 请求头 */
    requestHeaders?: string
    /** 请求体 */
    requestBody?: string
    /** 响应头 */
    responseHeaders?: string
    /** 关联的变更事件编号 */
    changeEventId?: string
    /** 操作模块 */
    title?: string
    /**
     * 操作类型，0 其他，1 新增，2 修改，3 删除，4 授权，5 导出，6 导入，7 强退，9 清空数据
     *
     * @see [BusinessType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BusinessType.java)
     */
    businessType?: number
    /** 处理请求的 Java 方法 */
    method?: string
    /**
     * HTTP 请求方法，可选 GET、POST、PUT、DELETE、PATCH、HEAD、OPTIONS
     *
     * @see [schema.options.requestMethod](../../table-filters.ts)
     * @see [LogRequestMethod.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogRequestMethod.java)
     */
    requestMethod?: string
    /**
     * 操作人类别，0 其他，1 后台，2 移动端，3 定时任务
     *
     * @see [operLogOperators](../../table-filters.ts)
     * @see [OperatorType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/OperatorType.java)
     */
    operatorType?: number
    /** 操作人员 */
    operName?: string
    /** 部门名称 */
    deptName?: string
    /** 请求地址 */
    operUrl?: string
    /** 操作地址 */
    operIp?: string
    /** 操作地点 */
    operLocation?: string
    /** 请求参数 */
    operParam?: string
    /** 返回参数 */
    jsonResult?: string
    /** 错误消息 */
    errorMsg?: string
    /** 操作时间 */
    operTime?: string
    /** 操作耗时，单位为毫秒 */
    costTime?: number
    /**
     * 执行状态，0 正常，1 异常
     *
     * @see [BusinessStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BusinessStatus.java)
     */
    status?: 0 | 1
}

/** 变更审计筛选条件。按事件分页时省略 eventId，展开事件时传入该编号。 */
export interface ChangeLogQuery extends BasePageDto {
    /**
     * 发起变更的功能标识，使用可见来源选项的 value
     *
     * @see {@link ChangeOptions.sources}
     * @see [ChangeSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeSource.java)
     */
    sourceKey?: string
    /**
     * 变更动作标识，使用动作选项的 value
     *
     * @see {@link ChangeOptions.actions}
     * @see [ChangeAction.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeAction.java)
     */
    actionKey?: string
    /** 操作人账号 */
    actorName?: string
    /** 操作人编号 */
    actorId?: string
    /**
     * 变更对象类型，取自当前账号可见的对象选项
     *
     * @see {@link ChangeOptions.objects}
     * @see [ChangeObjectType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeObjectType.java)
     */
    objectType?: string
    /** 业务记录编号，使用时须同时指定 objectType */
    objectId?: string
    /** 业务记录名称 */
    objectName?: string
    /**
     * 变更字段标识，取自字段筛选选项
     *
     * @see {@link ChangeOptions.fields}
     */
    fieldKey?: string
    /** 按操作日志编号查找对应变更批次 */
    operationId?: string
    /** 要展开的变更事件编号，省略时按事件汇总 */
    eventId?: string
    /** 变更时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginTime?: string
    /** 变更时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endTime?: string
}

/** 按可见范围返回的变更摘要，受限删除记录可能省略对象和字段信息。 */
export type ChangeLog = {
    /** 变更事件编号 */
    eventId?: string
    /** 操作人账号 */
    actorName: string
    /** 操作人编号 */
    actorId?: string
    /** 变更动作名称 */
    actionName: string
    /** 发起变更的功能名称 */
    sourceName?: string
    /**
     * 变更对象类型，取自当前账号可见的对象选项
     *
     * @see {@link ChangeOptions.objects}
     * @see [ChangeObjectType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeObjectType.java)
     */
    objectType?: string
    /** 业务记录名称 */
    objectName?: string
    /** 业务记录编号 */
    objectId?: string
    /** 变更发生时间 */
    createTime: string
    /** 当前事件中可见的变更记录数 */
    recordCount?: number
    /** 单条变更的字段明细 */
    fields?: ChangeField[]
}

/** 单个字段的变更前后值，敏感内容按查看权限脱敏。 */
export interface ChangeField {
    /** 变更字段的稳定标识 */
    key: string
    /** 字段显示名称 */
    label: string
    /** 变更前的显示值，可为空 */
    beforeValue: string | null
    /** 变更后的显示值，可为空 */
    afterValue: string | null
    /** 该字段值是否已按查看权限脱敏 */
    masked: boolean
}

/** 工作台展示的事件或事件内的单条变更记录。 */
export type ChangeRow = Required<Pick<ChangeLog, 'eventId' | 'actionName' | 'objectType' | 'objectName' | 'recordCount' | 'fields'>> & ChangeLog

/** 变更日志筛选选项。 */
export interface ChangeOption {
    /** 提交给筛选接口的标识 */
    value: string
    /** 显示名称 */
    label: string
}

/** 按当前权限返回的变更日志筛选项。 */
export type ChangeOptions = {
    /**
     * 可见的发起功能选项
     *
     * @see [ChangeSource.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeSource.java)
     */
    sources: ChangeOption[]
    /**
     * 变更动作选项
     *
     * @see [ChangeAction.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeAction.java)
     */
    actions: ChangeOption[]
    /** 可筛选字段 */
    fields: ChangeOption[]
    /**
     * 当前账号可见的对象类型
     *
     * @see [ChangeObjectType.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/ChangeObjectType.java)
     */
    objects: ChangeOption[]
}
