package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.annotation.EnumCode;
import com.ruoyi.common.constant.RegionConstants;
import com.ruoyi.common.enums.EnableStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 启用或停用地区的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class RegionStatusDto {
    /** 原六位行政区划代码，必填且不可更改 */
    @Pattern(regexp = RegionConstants.CODE, message = "行政区划代码应为六位数字")
    private String regionCode;

    /**
     * 地区状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @NotBlank(message = "状态不能为空")
    @EnumCode(value = EnableStatus.class, message = "地区状态无效")
    private String status;

    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull(message = "版本号不能为空")
    @PositiveOrZero(message = "版本号不能小于0")
    private Integer version;
}
