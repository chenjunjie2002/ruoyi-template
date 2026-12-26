package com.ruoyi.common.core.domain.pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 列表与导出使用相同的筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysDictDataQueryPojo {
    private String dictType;
    private String dictLabel;
    private String status;
    private String filterDictCode;
    private String filterDictValue;
    private Long filterDictSort;
    private String filterRemark;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterCssClass;
    private String filterListClass;
    private String filterIsDefault;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
}
