package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 操作日志列表筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysOperLogListDto extends BasePageDto {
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
    private String filterParentOperId;
    private String filterPreviousOperId;
    private String filterServiceName;
    private String filterRequestHeaders;
    private String filterRequestBody;
    private String filterResponseHeaders;
    private Integer filterHttpStatus;
    private Integer filterBusinessCode;
    private String beginTime;
    private String endTime;
    private String filterOperId;
    private String beginOperTime;
    private String endOperTime;
    private Long filterCostTime;
    private String filterMethod;
    private String filterRequestMethod;
    private Integer filterOperatorType;
    private String filterDeptName;
    private String filterOperUrl;
    private String filterOperLocation;
    private String filterOperParam;
    private String filterJsonResult;
    private String filterErrorMsg;
    private String orderByColumn;
    private String isAsc;
}
