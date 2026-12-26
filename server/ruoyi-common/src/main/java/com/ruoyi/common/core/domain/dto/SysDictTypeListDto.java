package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 字典类型列表筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysDictTypeListDto extends BasePageDto {
    private String dictName;
    private String dictType;
    private String status;
    private String beginTime;
    private String endTime;
    private String filterDictId;
    private String filterRemark;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
}
