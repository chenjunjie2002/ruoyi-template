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

/** 修改地区资料，使用原行政区划代码和读取时的版本号。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class RegionEditDto {
    /** 原六位行政区划代码，必填且不可更改 */
    @Pattern(regexp = RegionConstants.CODE, message = "行政区划代码应为六位数字")
    private String regionCode;

    /** 地区名称 */
    @NotBlank(message = "地区名称不能为空")
    @Size(max = 100, message = "地区名称长度不能超过{max}个字符")
    private String regionName;

    /** 地区简称，最多 8 个字符 */
    @Size(max = 8, message = "地区简称不能超过8个字符")
    private String regionAbbr;

    /** 默认邮编，六位数字字符串 */
    @Pattern(regexp = RegionConstants.POSTAL_CODE, message = "默认邮编应为六位数字")
    private String postalCode;

    /** 中心经度（GCJ-02），范围 -180 至 180，与纬度成对提供 */
    @DecimalMin(value = "-180", message = "中心经度不能小于-180")
    @DecimalMax(value = "180", message = "中心经度不能大于180")
    @Digits(integer = 3, fraction = 8, message = "中心经度最多保留8位小数")
    private BigDecimal centerLongitude;

    /** 中心纬度（GCJ-02），范围 -90 至 90，与经度成对提供 */
    @DecimalMin(value = "-90", message = "中心纬度不能小于-90")
    @DecimalMax(value = "90", message = "中心纬度不能大于90")
    @Digits(integer = 2, fraction = 8, message = "中心纬度最多保留8位小数")
    private BigDecimal centerLatitude;

    /** 上级区划代码，省级填 0 */
    @NotBlank(message = "上级代码不能为空")
    @Pattern(regexp = RegionConstants.PARENT_CODE, message = "上级代码无效")
    private String parentCode;

    /**
     * 行政区划层级
     *
     * @see com.ruoyi.common.enums.RegionLevel
     */
    @NotNull(message = "请选择行政级别")
    @Min(value = RegionConstants.PROVINCE, message = "行政级别无效")
    @Max(value = RegionConstants.COUNTY, message = "行政级别无效")
    private Integer regionLevel;

    /** 显示顺序，值越小越靠前 */
    @NotNull(message = "显示顺序不能为空")
    @PositiveOrZero(message = "显示顺序不能小于0")
    private Integer orderNum;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过{max}个字符")
    private String remark;

    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull(message = "版本号不能为空")
    @PositiveOrZero(message = "版本号不能小于0")
    private Integer version;
}
