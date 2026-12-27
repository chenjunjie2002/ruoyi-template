package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 按 IP 地址查询归属地的上游请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class IpLocationDto {
    /** 待查询归属地的 IP 地址 */
    private String ip;
    /** 是否要求上游返回 JSON */
    private boolean json;
}
