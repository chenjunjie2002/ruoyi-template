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
     * 业务类型（0其它 1新增 2修改 3删除）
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
     * 请求方式
     */
    @TableField(value = "`request_method`")
    @Size(max = 10, message = "请求方式最大长度要小于 10")
    private String requestMethod;

    /**
     * 操作类别（0其它 1后台用户 2手机端用户）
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
     * 操作状态（0正常 1异常）
     */
    @TableField(value = "`status`")
    private Integer status;

    /**
     * 调用开始时间
     */
    @TableField(value = "`oper_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date operTime;

    /**
     * 消耗时间
     */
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

    public static final String COL_ID = "id";
    public static final String COL_TITLE = "title";
    public static final String COL_BUSINESS_TYPE = "business_type";
    public static final String COL_METHOD = "method";
    public static final String COL_REQUEST_METHOD = "request_method";
    public static final String COL_OPERATOR_TYPE = "operator_type";
    public static final String COL_OPER_NAME = "oper_name";
    public static final String COL_DEPT_NAME = "dept_name";
    public static final String COL_OPER_IP = "oper_ip";
    public static final String COL_OPER_LOCATION = "oper_location";
    public static final String COL_STATUS = "status";
    public static final String COL_OPER_TIME = "oper_time";
    public static final String COL_COST_TIME = "cost_time";
    public static final String COL_CHANGE_EVENT_ID = "change_event_id";
    public static final String COL_TRACE_ID = "trace_id";
    public static final String COL_PARENT_SYS_OPER_LOG_ID = "parent_sys_oper_log_id";
    public static final String COL_PREVIOUS_SYS_OPER_LOG_ID = "previous_sys_oper_log_id";
    public static final String COL_LOG_SOURCE = "log_source";
    public static final String COL_SERVICE_NAME = "service_name";
    public static final String COL_HTTP_STATUS = "http_status";
    public static final String COL_BUSINESS_CODE = "business_code";
    public static final String COL_CLEARABLE = "clearable";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_VERSION = "version";
    public static final String COL_REMARK = "remark";
    public static final String COL_OPER_URL = "oper_url";
    public static final String COL_OPER_PARAM = "oper_param";
    public static final String COL_JSON_RESULT = "json_result";
    public static final String COL_ERROR_MSG = "error_msg";
    public static final String COL_REQUEST_HEADERS = "request_headers";
    public static final String COL_REQUEST_BODY = "request_body";
    public static final String COL_RESPONSE_HEADERS = "response_headers";
}