package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 操作日志详情。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysOperLogDetailVo {
    /**
     * 操作日志编号，也是调用链中的节点编号
     *
     * @required
     * @NotNull
     */
    private String operId;
    /**
     * 同一次调用链共享的标识
     *
     * @required
     * @NotNull
     */
    private String traceId;
    /**
     * 直接发起本次调用的父节点编号
     *
     * @required
     * @Nullable
     */
    private String parentOperId;
    /**
     * 同一执行分支内的前序节点编号
     *
     * @required
     * @Nullable
     */
    private String previousOperId;
    /**
     * 日志来源
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.LogSource
     */
    private String logSource;
    /**
     * 调用所涉及的服务名称
     *
     * @required
     * @Nullable
     */
    private String serviceName;
    /**
     * 操作状态
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.BusinessStatus
     */
    private Integer status;
    /**
     * 调用开始时间（yyyy-MM-dd HH:mm:ss.SSS）
     *
     * @required
     * @Nullable
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Date operTime;
    /**
     * 调用耗时（毫秒）
     *
     * @required
     * @Nullable
     */
    private Long costTime;
    /**
     * 操作模块标题
     *
     * @required
     * @Nullable
     */
    private String title;
    /**
     * 被调用的 Java 方法
     *
     * @required
     * @Nullable
     */
    private String method;
    /**
     * HTTP 响应状态码
     *
     * @required
     * @Nullable
     */
    private Integer httpStatus;
    /**
     * 响应中的业务状态码
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    private Integer businessCode;
    /**
     * 是否允许清除该条日志
     *
     * @required
     * @NotNull
     */
    private Boolean clearable;
    /**
     * 关联的变更操作编号，可用于检索变更批次
     *
     * @required
     * @Nullable
     */
    private String changeEventId;
    /**
     * 业务操作类型
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.BusinessType
     */
    private Integer businessType;
    /**
     * 操作人类别
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.OperatorType
     */
    private Integer operatorType;
    /**
     * 操作人账号
     *
     * @required
     * @Nullable
     */
    private String operName;
    /**
     * 部门名称
     *
     * @required
     * @Nullable
     */
    private String deptName;
    /**
     * 请求地址
     *
     * @required
     * @Nullable
     */
    private String operUrl;
    /**
     * 操作来源 IP 地址
     *
     * @required
     * @Nullable
     */
    private String operIp;
    /**
     * 操作 IP 所在地
     *
     * @required
     * @Nullable
     */
    private String operLocation;
    /**
     * HTTP 请求方法
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.LogRequestMethod
     */
    private String requestMethod;
    /**
     * 记录的请求参数
     *
     * @required
     * @Nullable
     */
    private String operParam;
    /**
     * 请求头
     *
     * @required
     * @Nullable
     */
    private String requestHeaders;
    /**
     * 请求正文
     *
     * @required
     * @Nullable
     */
    private String requestBody;
    /**
     * 响应头
     *
     * @required
     * @Nullable
     */
    private String responseHeaders;
    /**
     * 响应正文
     *
     * @required
     * @Nullable
     */
    private String jsonResult;
    /**
     * 调用失败时记录的错误信息
     *
     * @required
     * @Nullable
     */
    private String errorMsg;
}
