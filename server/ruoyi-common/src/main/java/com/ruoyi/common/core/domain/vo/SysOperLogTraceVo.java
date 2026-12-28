package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 调用链中的一个操作节点及其执行关系。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysOperLogTraceVo {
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
}
