import type {BaseEntity, BasePageDto} from '../common'

/** 登录日志分页查询参数 */
export interface LogininforQueryParams extends BasePageDto {
    /**
     * 排序字段，可选 userName 或 loginTime
     *
     * @see [LoginLogSortField.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LoginLogSortField.java)
     */
    orderByColumn?: string
    /**
     * 排序方向，ascending 升序，descending 降序
     *
     * @see [LogSortDirection.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogSortDirection.java)
     */
    isAsc?: string
    /** 登录来源 IP */
    ipaddr?: string
    /** 用户名称 */
    userName?: string
    /**
     * 登录结果，0 成功，1 失败
     *
     * @see [LoginStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LoginStatus.java)
     */
    status?: string
    /** 登录时间下限 */
    beginTime?: string
    /** 登录时间上限 */
    endTime?: string
    /** 精确匹配登录日志编号 */
    filterInfoId?: string
    /** 登录地点关键字 */
    filterLoginLocation?: string
    /** 操作系统关键字 */
    filterOs?: string
    /** 浏览器关键字 */
    filterBrowser?: string
    /** 登录提示关键字 */
    filterMsg?: string
    /** 登录时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginLoginTime?: string
    /** 登录时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endLoginTime?: string
}

/** 登录日志信息 */
export type SysLogininfor = BaseEntity & {
    /** 登录日志编号 */
    infoId?: string
    /** 用户账号 */
    userName?: string
    /** 登录来源 IP */
    ipaddr?: string
    /** 登录地点 */
    loginLocation?: string
    /** 浏览器 */
    browser?: string
    /** 操作系统 */
    os?: string
    /** 提示消息 */
    msg?: string
    /** 访问时间 */
    loginTime?: Date
    /**
     * 登录结果，0 成功，1 失败
     *
     * @see [LoginStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LoginStatus.java)
     */
    status?: '0' | '1'
}
