package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.ScheduleConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改定时任务。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysJobEditDto {
    @NotNull(message = "定时任务编号不能为空")
    private Long jobId;
    @NotBlank(message = "任务名称不能为空")
    @Size(min = 0, max = 64, message = "任务名称不能超过64个字符")
    private String jobName;
    @Size(min = 0, max = 64, message = "任务组名不能超过64个字符")
    private String jobGroup;
    @NotBlank(message = "调用目标字符串不能为空")
    @Size(min = 0, max = 500, message = "调用目标字符串长度不能超过500个字符")
    private String invokeTarget;
    @NotBlank(message = "Cron执行表达式不能为空")
    @Size(min = 0, max = 255, message = "Cron执行表达式不能超过255个字符")
    private String cronExpression;
    private String misfirePolicy = ScheduleConstants.MISFIRE_DEFAULT;
    private String concurrent;
    private String status;
    private String remark;
}
