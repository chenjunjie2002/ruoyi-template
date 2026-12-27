package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/**
 * 操作日志记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_oper_log`", excludeProperty = BaseEntity.Fields.delFlag)
public class SysOperLog extends BaseEntity {
    /**
     * 日志主键，亦为节点编号
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "日志主键，亦为节点编号最大长度要小于 32")
    private String id;

    /**
     * 模块标题
     */
    @TableField(value = "`title`")
    @Size(max = 50, message = "模块标题最大长度要小于 50")
    private String title;

    /**
     * 业务操作类型
     *
     * @see com.ruoyi.common.enums.BusinessType
     */
    @TableField(value = "`business_type`")
    private Integer businessType;

    /**
     * 方法名称
     */
    @TableField(value = "`method`")
    @Size(max = 512, message = "方法名称最大长度要小于 512")
    private String method;

    /**
     * HTTP 请求方法
     *
     * @see com.ruoyi.common.enums.LogRequestMethod
     */
    @TableField(value = "`request_method`")
    @Size(max = 10, message = "请求方式最大长度要小于 10")
    private String requestMethod;

    /**
     * 操作人类别
     *
     * @see com.ruoyi.common.enums.OperatorType
     */
    @TableField(value = "`operator_type`")
    private Integer operatorType;

    /**
     * 操作人员
     */
    @TableField(value = "`oper_name`")
    @Size(max = 50, message = "操作人员最大长度要小于 50")
    private String operName;

    /**
     * 部门名称
     */
    @TableField(value = "`dept_name`")
    @Size(max = 50, message = "部门名称最大长度要小于 50")
    private String deptName;

    /**
     * 主机地址
     */
    @TableField(value = "`oper_ip`")
    @Size(max = 128, message = "主机地址最大长度要小于 128")
    private String operIp;

    /**
     * 操作地点
     */
    @TableField(value = "`oper_location`")
    @Size(max = 255, message = "操作地点最大长度要小于 255")
    private String operLocation;

    /**
     * 操作状态
     *
     * @see com.ruoyi.common.enums.BusinessStatus
     */
    @TableField(value = "`status`")
    private Integer status;

    /**
     * 调用开始时间
     */
    @TableField(value = "`oper_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date operTime;

    /** 调用耗时（毫秒） */
    @TableField(value = "`cost_time`")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long costTime;

    /**
     * 变更操作编号
     */
    @TableField(value = "`change_event_id`")
    @Size(max = 32, message = "变更操作编号最大长度要小于 32")
    private String changeEventId;

    /**
     * 调用链编号
     */
    @TableField(value = "`trace_id`")
    @Size(max = 128, message = "调用链编号最大长度要小于 128")
    @NotBlank(message = "调用链编号不能为空")
    private String traceId;

    /**
     * 实际父节点，关联 sys_oper_log.id
     */
    @TableField(value = "`parent_sys_oper_log_id`")
    @Size(max = 32, message = "实际父节点，关联 sys_oper_log.id最大长度要小于 32")
    private String parentSysOperLogId;

    /**
     * 分支内前序节点，关联 sys_oper_log.id
     */
    @TableField(value = "`previous_sys_oper_log_id`")
    @Size(max = 32, message = "分支内前序节点，关联 sys_oper_log.id最大长度要小于 32")
    private String previousSysOperLogId;

    /**
     * 日志来源
     *
     * @see com.ruoyi.common.enums.LogSource
     */
    @TableField(value = "`log_source`")
    @Size(max = 16, message = "日志来源最大长度要小于 16")
    @NotBlank(message = "日志来源不能为空")
    private String logSource;

    /**
     * 服务名称
     */
    @TableField(value = "`service_name`")
    @Size(max = 255, message = "服务名称最大长度要小于 255")
    private String serviceName;

    /**
     * HTTP 状态码
     */
    @TableField(value = "`http_status`")
    private Integer httpStatus;

    /**
     * 业务返回码
     *
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    @TableField(value = "`business_code`")
    private Integer businessCode;

    /**
     * 是否允许清除（1是 0否）
     */
    @TableField(value = "`clearable`")
    @NotNull(message = "是否允许清除（1是 0否）不能为null")
    private Boolean clearable;

    /**
     * 请求地址
     */
    @TableField(value = "`oper_url`")
    private String operUrl;

    /**
     * 请求参数
     */
    @TableField(value = "`oper_param`")
    private String operParam;

    /**
     * 响应体
     */
    @TableField(value = "`json_result`")
    private String jsonResult;

    /**
     * 异常信息
     */
    @TableField(value = "`error_msg`")
    private String errorMsg;

    /**
     * 请求头
     */
    @TableField(value = "`request_headers`")
    private String requestHeaders;

    /**
     * 请求体
     */
    @TableField(value = "`request_body`")
    private String requestBody;

    /**
     * 响应头
     */
    @TableField(value = "`response_headers`")
    private String responseHeaders;

    /** 日志主键对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 模块标题对应的数据库列名 */
    public static final String COL_TITLE = "title";
    /** 业务类型对应的数据库列名 */
    public static final String COL_BUSINESS_TYPE = "business_type";
    /** 方法名称对应的数据库列名 */
    public static final String COL_METHOD = "method";
    /** 请求方式对应的数据库列名 */
    public static final String COL_REQUEST_METHOD = "request_method";
    /** 操作类别对应的数据库列名 */
    public static final String COL_OPERATOR_TYPE = "operator_type";
    /** 操作人员对应的数据库列名 */
    public static final String COL_OPER_NAME = "oper_name";
    /** 部门名称对应的数据库列名 */
    public static final String COL_DEPT_NAME = "dept_name";
    /** 主机地址对应的数据库列名 */
    public static final String COL_OPER_IP = "oper_ip";
    /** 操作地点对应的数据库列名 */
    public static final String COL_OPER_LOCATION = "oper_location";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 调用开始时间对应的数据库列名 */
    public static final String COL_OPER_TIME = "oper_time";
    /** 消耗时间对应的数据库列名 */
    public static final String COL_COST_TIME = "cost_time";
    /** 变更操作编号对应的数据库列名 */
    public static final String COL_CHANGE_EVENT_ID = "change_event_id";
    /** 调用链编号对应的数据库列名 */
    public static final String COL_TRACE_ID = "trace_id";
    /** 实际父节点对应的数据库列名 */
    public static final String COL_PARENT_SYS_OPER_LOG_ID = "parent_sys_oper_log_id";
    /** 分支内前序节点对应的数据库列名 */
    public static final String COL_PREVIOUS_SYS_OPER_LOG_ID = "previous_sys_oper_log_id";
    /** 日志来源对应的数据库列名 */
    public static final String COL_LOG_SOURCE = "log_source";
    /** 服务名称对应的数据库列名 */
    public static final String COL_SERVICE_NAME = "service_name";
    /** HTTP 状态码对应的数据库列名 */
    public static final String COL_HTTP_STATUS = "http_status";
    /** 业务返回码对应的数据库列名 */
    public static final String COL_BUSINESS_CODE = "business_code";
    /** 是否允许清除对应的数据库列名 */
    public static final String COL_CLEARABLE = "clearable";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 请求地址对应的数据库列名 */
    public static final String COL_OPER_URL = "oper_url";
    /** 请求参数对应的数据库列名 */
    public static final String COL_OPER_PARAM = "oper_param";
    /** 响应体对应的数据库列名 */
    public static final String COL_JSON_RESULT = "json_result";
    /** 异常信息对应的数据库列名 */
    public static final String COL_ERROR_MSG = "error_msg";
    /** 请求头对应的数据库列名 */
    public static final String COL_REQUEST_HEADERS = "request_headers";
    /** 请求体对应的数据库列名 */
    public static final String COL_REQUEST_BODY = "request_body";
    /** 响应头对应的数据库列名 */
    public static final String COL_RESPONSE_HEADERS = "response_headers";
}