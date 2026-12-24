package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 生成表列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class GenTableListDto {
    private String tableName;
    private String tableComment;
    private String beginTime;
    private String endTime;
    private Long filterTableId;
    private String filterClassName;
    private String beginCreateTime;
    private String endCreateTime;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterSubTableName;
    private String filterSubTableFkName;
    private String filterTplCategory;
    private String filterTplWebType;
    private String filterPackageName;
    private String filterModuleName;
    private String filterBusinessName;
    private String filterFunctionName;
    private String filterFunctionAuthor;
    private Integer filterFormColNum;
    private String filterGenType;
    private String filterGenPath;
    private String filterOptions;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String filterRemark;
}
