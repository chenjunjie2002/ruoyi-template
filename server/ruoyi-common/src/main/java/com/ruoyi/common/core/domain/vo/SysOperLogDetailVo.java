package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysOperLogDetailVo {
    private String operId;
    private String traceId;
    private String parentOperId;
    private String previousOperId;
    private String logSource;
    private String serviceName;
    private Integer status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Date operTime;
    private Long costTime;
    private String title;
    private String method;
    private Integer httpStatus;
    private Integer businessCode;
    private Boolean clearable;
    private String changeEventId;
    private Integer businessType;
    private Integer operatorType;
    private String operName;
    private String deptName;
    private String operUrl;
    private String operIp;
    private String operLocation;
    private String requestMethod;
    private String operParam;
    private String requestHeaders;
    private String requestBody;
    private String responseHeaders;
    private String jsonResult;
    private String errorMsg;
}
