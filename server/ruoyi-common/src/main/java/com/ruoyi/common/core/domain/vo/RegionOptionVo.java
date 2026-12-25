package com.ruoyi.common.core.domain.vo;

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
public class RegionOptionVo {
    private String regionCode;

    private String parentCode;

    private String regionName;

    private String regionAbbr;

    private String postalCode;

    private BigDecimal centerLongitude;

    private BigDecimal centerLatitude;

    private Integer regionLevel;

    private String status;
}
