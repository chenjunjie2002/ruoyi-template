package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/**
 * 操作日志记录表 oper_log
 *
 * @author ruoyi
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_oper_log`", excludeProperty = {"createBy", "createTime", "updateBy", "updateTime", "remark", "delFlag"})
public class SysOperLog extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /**
     * 日志主键
     */
    @Excel(name = "操作序号")
    @TableId(value = "oper_id", type = IdType.ASSIGN_ID)
    private String operId;

    /** 仅在对应变更审计成功提交后填写。 */
    @Excel(name = "变更操作编号")
    @TableField(value = "change_event_id")
    private String changeEventId;

    @Excel(name = "调用链编号")
    @TableField(value = "`trace_id`")
    private String traceId;

    @Excel(name = "实际父节点")
    @TableField(value = "`parent_oper_id`")
    private String parentOperId;

    @Excel(name = "前序节点")
    @TableField(value = "`previous_oper_id`")
    private String previousOperId;

    @Excel(name = "日志来源", readConverterExp = "CONTROLLER=Controller,FEIGN=Feign,XXL_JOB=定时任务")
    @TableField(value = "`log_source`")
    private String logSource;

    @Excel(name = "服务名称")
    @TableField(value = "`service_name`")
    private String serviceName;

    @Excel(name = "HTTP 状态码")
    @TableField(value = "`http_status`")
    private Integer httpStatus;

    @Excel(name = "业务返回码")
    @TableField(value = "`business_code`")
    private Integer businessCode;

    @Excel(name = "清除类型", readConverterExp = "true=可清除,false=不可清除")
    @TableField(value = "`clearable`")
    private Boolean clearable;

    @TableField(value = "`request_headers`")
    private String requestHeaders;

    @TableField(value = "`request_body`")
    private String requestBody;

    @TableField(value = "`response_headers`")
    private String responseHeaders;

    /**
     * 操作模块
     */
    @Excel(name = "操作模块")
    @TableField(value = "`title`")
    private String title;

    /**
     * 业务类型（0其它 1新增 2修改 3删除）
     */
    @Excel(name = "业务类型", readConverterExp = "0=其它,1=新增,2=修改,3=删除,4=授权,5=导出,6=导入,7=强退,8=生成代码,9=清空数据")
    @TableField(value = "`business_type`")
    private Integer businessType;

    /**
     * 业务类型数组
     */
    @TableField(exist = false)
    private Integer[] businessTypes;

    /**
     * 请求方法
     */
    @Excel(name = "请求方法")
    @TableField(value = "`method`")
    private String method;

    /**
     * 请求方式
     */
    @Excel(name = "请求方式")
    @TableField(value = "`request_method`")
    private String requestMethod;

    /**
     * 操作类别（0其它 1后台用户 2手机端用户 3定时任务）
     */
    @Excel(name = "操作类别", readConverterExp = "0=其它,1=后台用户,2=手机端用户,3=定时任务")
    @TableField(value = "`operator_type`")
    private Integer operatorType;

    /**
     * 操作人员
     */
    @Excel(name = "操作人员")
    @TableField(value = "`oper_name`")
    private String operName;

    /**
     * 部门名称
     */
    @Excel(name = "部门名称")
    @TableField(value = "`dept_name`")
    private String deptName;

    /**
     * 请求url
     */
    @TableField(value = "`oper_url`")
    private String operUrl;

    /**
     * 操作地址
     */
    @Excel(name = "操作地址")
    @TableField(value = "`oper_ip`")
    private String operIp;

    /**
     * 操作地点
     */
    @Excel(name = "操作地点")
    @TableField(value = "`oper_location`")
    private String operLocation;

    /**
     * 请求参数
     */
    @TableField(value = "`oper_param`")
    private String operParam;

    /**
     * 返回参数
     */
    @TableField(value = "`json_result`")
    private String jsonResult;

    /**
     * 操作状态（0正常 1异常）
     */
    @Excel(name = "状态", readConverterExp = "0=正常,1=异常")
    @TableField(value = "`status`")
    private Integer status;

    /**
     * 错误消息
     */
    @TableField(value = "`error_msg`")
    private String errorMsg;

    /**
     * 操作时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    @Excel(name = "操作时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss.SSS")
    @TableField(value = "`oper_time`")
    private Date operTime;

    /**
     * 消耗时间
     */
    @Excel(name = "消耗时间", suffix = "毫秒")
    @TableField(value = "`cost_time`")
    private Long costTime;

    public static final String COL_CHANGE_EVENT_ID = "change_event_id";
    public static final String COL_TRACE_ID = "trace_id";
    public static final String COL_PARENT_OPER_ID = "parent_oper_id";
    public static final String COL_PREVIOUS_OPER_ID = "previous_oper_id";
    public static final String COL_LOG_SOURCE = "log_source";
    public static final String COL_SERVICE_NAME = "service_name";
    public static final String COL_HTTP_STATUS = "http_status";
    public static final String COL_BUSINESS_CODE = "business_code";
    public static final String COL_CLEARABLE = "clearable";
    public static final String COL_REQUEST_HEADERS = "request_headers";
    public static final String COL_REQUEST_BODY = "request_body";
    public static final String COL_RESPONSE_HEADERS = "response_headers";
    public static final String COL_OPER_ID = "oper_id";
    public static final String COL_TITLE = "title";
    public static final String COL_BUSINESS_TYPE = "business_type";
    public static final String COL_METHOD = "method";
    public static final String COL_REQUEST_METHOD = "request_method";
    public static final String COL_OPERATOR_TYPE = "operator_type";
    public static final String COL_OPER_NAME = "oper_name";
    public static final String COL_DEPT_NAME = "dept_name";
    public static final String COL_OPER_URL = "oper_url";
    public static final String COL_OPER_IP = "oper_ip";
    public static final String COL_OPER_LOCATION = "oper_location";
    public static final String COL_OPER_PARAM = "oper_param";
    public static final String COL_JSON_RESULT = "json_result";
    public static final String COL_STATUS = "status";
    public static final String COL_ERROR_MSG = "error_msg";
    public static final String COL_OPER_TIME = "oper_time";
    public static final String COL_COST_TIME = "cost_time";
}
