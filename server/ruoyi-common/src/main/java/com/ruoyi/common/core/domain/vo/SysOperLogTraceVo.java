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
public class SysOperLogTraceVo {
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
}
