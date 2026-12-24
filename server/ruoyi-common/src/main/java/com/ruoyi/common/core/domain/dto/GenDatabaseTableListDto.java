package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 待导入物理表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class GenDatabaseTableListDto {
    private String tableName;
    private String tableComment;
    private String beginCreateTime;
    private String endCreateTime;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String beginTime;
    private String endTime;
}
