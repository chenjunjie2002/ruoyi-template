package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 系统参数列表筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysConfigListDto extends BasePageDto {
    private String configName;
    private String configKey;
    private String configType;
    private String beginTime;
    private String endTime;
    private String filterConfigId;
    private String filterConfigValue;
    private String filterRemark;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
}
