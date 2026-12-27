package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 同步年度节假日公告的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysHolidaySyncDto {
    /** 公历年份，最早为 2007 年，最晚为按北京时间计算的下一年 */
    @NotNull
    private Integer year;
}
