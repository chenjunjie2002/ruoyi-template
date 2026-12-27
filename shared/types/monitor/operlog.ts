import type {BaseEntity, BasePageDto} from '../common'
import type {operLogSources} from '../../table-filters'

/** 操作日志分页查询参数 */
export interface OperlogQueryParams extends BasePageDto {
    orderByColumn?: string
    isAsc?: string
    traceId?: string
    logSource?: keyof typeof operLogSources
    clearable?: boolean
    changeEventId?: string
    /** 操作地址 */
    operIp?: string
    /** 系统模块 */
    title?: string
    /** 操作人员 */
    operName?: string
    /** 类型 */
    businessType?: number
    /** 状态 */
    status?: string
    /** 扩展筛选条件 */
    beginTime?: string
    endTime?: string
    businessTypes?: number[]
    filterParentOperId?: string
    filterPreviousOperId?: string
    filterServiceName?: string
    filterRequestHeaders?: string
    filterRequestBody?: string
    filterResponseHeaders?: string
    filterHttpStatus?: string | number
    filterBusinessCode?: string | number
    filterOperId?: string
    beginOperTime?: string
    endOperTime?: string
    filterCostTime?: string
    filterMethod?: string
    filterRequestMethod?: string
    filterOperatorType?: string | number
    filterDeptName?: string
    filterOperUrl?: string
    filterOperLocation?: string
    filterOperParam?: string
    filterJsonResult?: string
    filterErrorMsg?: string
}

/** 操作日志信息 */
export type SysOperLog = BaseEntity & {
    /** 操作日志编号 */
    operId?: string
    traceId?: string
    parentOperId?: string
    previousOperId?: string
    logSource?: keyof typeof operLogSources
    serviceName?: string
    clearable?: boolean
    httpStatus?: number
    businessCode?: number
    requestHeaders?: string
    requestBody?: string
    responseHeaders?: string
    changeEventId?: string
    /** 操作模块 */
    title?: string
    /** 业务类型（0=其它,1=新增,2=修改,3=删除,4=授权,5=导出,6=导入,7=强退,8=生成代码,9=清空数据） */
    businessType?: number
    /** 请求方法 */
    method?: string
    /** 请求方式 */
    requestMethod?: string
    /** 操作类别 */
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
    /** 消耗时间 */
    costTime?: number
    /** 状态（0正常 1异常） */
    status?: 0 | 1
}

export interface ChangeLogQuery extends BasePageDto {
    sourceKey?: string
    actionKey?: string
    actorName?: string
    actorId?: string
    objectType?: string
    objectId?: string
    objectName?: string
    fieldKey?: string
    operationId?: string
    eventId?: string
    beginTime?: string
    endTime?: string
}

export type ChangeLog = {
    eventId?: string
    actorName: string
    actorId?: string
    actionName: string
    sourceName?: string
    objectType?: string
    objectName?: string
    objectId?: string
    createTime: string
    recordCount?: number
    fields?: ChangeField[]
}

export interface ChangeField {
    key: string
    label: string
    beforeValue: string | null
    afterValue: string | null
    masked: boolean
}

export type ChangeRow = Required<Pick<ChangeLog, 'eventId' | 'actionName' | 'objectType' | 'objectName' | 'recordCount' | 'fields'>> & ChangeLog

export interface ChangeOption {
    value: string
    label: string
}

export type ChangeOptions = {
    sources: ChangeOption[]
    actions: ChangeOption[]
    fields: ChangeOption[]
    objects: ChangeOption[]
}
