package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.RegionConstants;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class RegionCreateDto {
    @NotBlank(message = "行政区划代码不能为空")
    @Pattern(regexp = RegionConstants.CODE, message = "行政区划代码应为六位数字")
    private String regionCode;

    @NotBlank(message = "地区名称不能为空")
    @Size(max = 100, message = "地区名称长度不能超过{max}个字符")
    private String regionName;

    @Size(max = 8, message = "地区简称不能超过8个字符")
    private String regionAbbr;

    @Pattern(regexp = RegionConstants.POSTAL_CODE, message = "默认邮编应为六位数字")
    private String postalCode;

    @DecimalMin(value = "-180", message = "中心经度不能小于-180")
    @DecimalMax(value = "180", message = "中心经度不能大于180")
    @Digits(integer = 3, fraction = 8, message = "中心经度最多保留8位小数")
    private BigDecimal centerLongitude;

    @DecimalMin(value = "-90", message = "中心纬度不能小于-90")
    @DecimalMax(value = "90", message = "中心纬度不能大于90")
    @Digits(integer = 2, fraction = 8, message = "中心纬度最多保留8位小数")
    private BigDecimal centerLatitude;

    @NotBlank(message = "上级代码不能为空")
    @Pattern(regexp = RegionConstants.PARENT_CODE, message = "上级代码无效")
    private String parentCode;

    @NotNull(message = "请选择行政级别")
    @Min(value = RegionConstants.PROVINCE, message = "行政级别无效")
    @Max(value = RegionConstants.COUNTY, message = "行政级别无效")
    private Integer regionLevel;

    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer orderNum;

    @NotBlank(message = "状态不能为空")
    @Pattern(regexp = RegionConstants.STATE, message = "地区状态无效")
    private String status;

    @Size(max = 500, message = "备注长度不能超过{max}个字符")
    private String remark;
}
