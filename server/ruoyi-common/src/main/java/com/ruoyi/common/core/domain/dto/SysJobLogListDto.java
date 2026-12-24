package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 调度日志列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysJobLogListDto {
    private String jobName;
    private String jobGroup;
    private String status;
    private String invokeTarget;
    private String beginTime;
    private String endTime;
    private Long filterJobLogId;
    private String filterJobMessage;
    private String beginCreateTime;
    private String endCreateTime;
    private String beginStartTime;
    private String endStartTime;
    private String beginEndTime;
    private String endEndTime;
    private String filterExceptionInfo;
}
