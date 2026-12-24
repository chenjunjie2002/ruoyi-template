package com.ruoyi.common.core.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class GenTableEditDto {
    @NotNull
    private Long tableId;
    @NotBlank(message = "表名称不能为空")
    private String tableName;
    @NotBlank(message = "表描述不能为空")
    private String tableComment;
    private String subTableName;
    private String subTableFkName;
    @NotBlank(message = "实体类名称不能为空")
    private String className;
    private String tplCategory;
    private String tplWebType;
    @NotBlank(message = "生成包路径不能为空")
    private String packageName;
    @NotBlank(message = "生成模块名不能为空")
    private String moduleName;
    @NotBlank(message = "生成业务名不能为空")
    private String businessName;
    @NotBlank(message = "生成功能名不能为空")
    private String functionName;
    @NotBlank(message = "作者不能为空")
    private String functionAuthor;
    private Integer formColNum;
    private String genType;
    private String genPath;
    private String remark;
    private String treeCode;
    private String treeParentCode;
    private String treeName;
    private String parentMenuId;
    private String genView;
    @NotNull
    @Valid
    private List<ColumnDto> columns;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class ColumnDto {
        private Long columnId;
        private Long tableId;
        private String columnName;
        private String columnComment;
        private String columnType;
        private String javaType;
        @NotBlank(message = "Java属性不能为空")
        private String javaField;
        private String isPk;
        private String isIncrement;
        private String isRequired;
        private String isInsert;
        private String isEdit;
        private String isList;
        private String isQuery;
        private String queryType;
        private String htmlType;
        private String dictType;
        private Integer sort;
    }
}
