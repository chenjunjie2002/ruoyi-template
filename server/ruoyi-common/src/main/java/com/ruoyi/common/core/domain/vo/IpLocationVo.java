package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 外部 IP 归属地服务返回的省市信息。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class IpLocationVo {
    /** IP 所在省份 */
    private String pro;
    /** IP 所在城市 */
    private String city;
}
