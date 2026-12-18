package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysOperLogExportDto {
    private String traceId;
    private String logSource;
    private Boolean clearable;
    private String changeEventId;
    private String operIp;
    private String title;
    private String operName;
    private Integer businessType;
    private Integer[] businessTypes;
    private Integer status;
    private Map<String, Object> params;
}
