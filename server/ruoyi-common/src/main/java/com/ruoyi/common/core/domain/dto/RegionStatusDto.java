package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.RegionConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class RegionStatusDto {
    @Pattern(regexp = RegionConstants.CODE, message = "行政区划代码应为六位数字")
    private String regionCode;

    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = RegionConstants.STATE, message = "地区状态无效")
    private String status;

    @NotNull(message = "版本号不能为空")
    @PositiveOrZero(message = "版本号不能小于0")
    private Integer version;
}
