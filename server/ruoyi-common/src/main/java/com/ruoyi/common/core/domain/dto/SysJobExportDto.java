package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 定时任务导出条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysJobExportDto {
    private String jobName;
    private String jobGroup;
    private String status;
    private String invokeTarget;
    private Long filterJobId;
    private String filterCronExpression;
    private String filterMisfirePolicy;
    private String filterConcurrent;
    private String filterCreateBy;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterRemark;
}
