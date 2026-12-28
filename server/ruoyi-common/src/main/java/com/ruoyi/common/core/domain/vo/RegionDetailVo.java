package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.math.BigDecimal;

/** 地区详情。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class RegionDetailVo {
    /**
     * 六位行政区划代码，以字符串传递
     *
     * @required
     * @NotNull
     */
    private String regionCode;

    /**
     * 地区名称
     *
     * @required
     * @NotNull
     */
    private String regionName;

    /**
     * 地区简称，最多 8 个字符
     *
     * @required
     * @Nullable
     */
    private String regionAbbr;

    /**
     * 默认邮编，六位数字字符串
     *
     * @required
     * @Nullable
     */
    private String postalCode;

    /**
     * 中心经度（GCJ-02），范围 -180 至 180，与纬度成对提供
     *
     * @required
     * @Nullable
     */
    private BigDecimal centerLongitude;

    /**
     * 中心纬度（GCJ-02），范围 -90 至 90，与经度成对提供
     *
     * @required
     * @Nullable
     */
    private BigDecimal centerLatitude;

    /**
     * 上级区划代码，省级填 0
     *
     * @required
     * @NotNull
     */
    private String parentCode;

    /**
     * 行政区划层级
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.RegionLevel
     */
    private Integer regionLevel;

    /**
     * 显示顺序，值越小越靠前
     *
     * @required
     * @NotNull
     */
    private Integer orderNum;

    /**
     * 地区状态
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.EnableStatus
     */
    private String status;

    /**
     * 备注
     *
     * @required
     * @Nullable
     */
    private String remark;

    /**
     * 记录版本号，修改时原样提交
     *
     * @required
     * @NotNull
     */
    private Integer version;
}
