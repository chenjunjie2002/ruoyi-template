package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 岗位导出条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysPostExportDto {
    private String postCode;
    private String postName;
    private String status;
    private String filterPostId;
    private Integer filterPostSort;
    private String beginCreateTime;
    private String endCreateTime;
    private String filterCreateBy;
    private String filterUpdateBy;
    private String beginUpdateTime;
    private String endUpdateTime;
    private String filterRemark;
}
