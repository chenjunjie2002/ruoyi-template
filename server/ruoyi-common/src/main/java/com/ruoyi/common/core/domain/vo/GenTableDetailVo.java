package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class GenTableDetailVo {
    private TableVo info;
    private List<ColumnVo> rows;
    private List<TableVo> tables;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class TableVo {
        private Long tableId;
        private String tableName;
        private String tableComment;
        private String subTableName;
        private String subTableFkName;
        private String className;
        private String tplCategory;
        private String tplWebType;
        private String packageName;
        private String moduleName;
        private String businessName;
        private String functionName;
        private String functionAuthor;
        private Integer formColNum;
        private String genType;
        private String genPath;
        private String options;
        private String treeCode;
        private String treeParentCode;
        private String treeName;
        private String parentMenuId;
        private String parentMenuName;
        private boolean view;
        private String createBy;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        private String updateBy;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;
        private String remark;
        private List<ColumnVo> columns;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class ColumnVo {
        private Long columnId;
        private Long tableId;
        private String columnName;
        private String columnComment;
        private String columnType;
        private String javaType;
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
