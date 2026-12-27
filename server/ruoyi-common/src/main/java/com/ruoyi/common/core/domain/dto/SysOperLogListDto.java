package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 操作日志列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysOperLogListDto extends BasePageDto {
    /** 同一次调用链共享的标识 */
    private String traceId;
    /**
     * 日志来源
     *
     * @see com.ruoyi.common.enums.LogSource
     */
    private String logSource;
    /** 是否允许清除该条日志 */
    private Boolean clearable;
    /** 关联的变更操作编号，可用于检索变更批次 */
    private String changeEventId;
    /** 操作来源 IP 地址关键字 */
    private String operIp;
    /** 操作模块标题关键字 */
    private String title;
    /** 操作人账号关键字 */
    private String operName;
    /**
     * 业务操作类型
     *
     * @see com.ruoyi.common.enums.BusinessType
     */
    private Integer businessType;
    /**
     * 业务操作类型编码列表，匹配任一项即可
     *
     * @see com.ruoyi.common.enums.BusinessType
     */
    private Integer[] businessTypes;
    /**
     * 操作状态
     *
     * @see com.ruoyi.common.enums.BusinessStatus
     */
    private Integer status;
    /** 直接发起本次调用的父节点编号 */
    private String filterParentOperId;
    /** 同一执行分支内的前序节点编号 */
    private String filterPreviousOperId;
    /** 调用所涉及的服务名称关键字 */
    private String filterServiceName;
    /** 请求头关键字 */
    private String filterRequestHeaders;
    /** 请求正文关键字 */
    private String filterRequestBody;
    /** 响应头关键字 */
    private String filterResponseHeaders;
    /** HTTP 响应状态码 */
    private Integer filterHttpStatus;
    /**
     * 响应中的业务状态码
     *
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    private Integer filterBusinessCode;
    /** 操作起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;
    /** 操作截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
    /** 操作日志编号，也是调用链中的节点编号 */
    private String filterOperId;
    /** 操作起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginOperTime;
    /** 操作截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endOperTime;
    /** 调用耗时（毫秒） */
    private Long filterCostTime;
    /** 被调用的 Java 方法关键字 */
    private String filterMethod;
    /**
     * HTTP 请求方法
     *
     * @see com.ruoyi.common.enums.LogRequestMethod
     */
    private String filterRequestMethod;
    /**
     * 操作人类别
     *
     * @see com.ruoyi.common.enums.OperatorType
     */
    private Integer filterOperatorType;
    /** 部门名称关键字 */
    private String filterDeptName;
    /** 请求地址关键字 */
    private String filterOperUrl;
    /** 操作 IP 所在地关键字 */
    private String filterOperLocation;
    /** 记录的请求参数关键字 */
    private String filterOperParam;
    /** 响应正文关键字 */
    private String filterJsonResult;
    /** 调用失败时记录的错误信息关键字 */
    private String filterErrorMsg;
    /**
     * 排序字段，未指定有效排序时按操作时间降序
     *
     * @see com.ruoyi.common.enums.OperLogSortField
     */
    private String orderByColumn;
    /**
     * 日志排序方向
     *
     * @see com.ruoyi.common.enums.LogSortDirection
     */
    private String isAsc;
}
