package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/**
 * EasyExcel 使用标准 JavaBean 访问器，表格列与持久化字段独立。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysOperLogPartPojo {
    @ExcelProperty("日志编号")
    private String operId;

    @ExcelProperty("字段")
    private String field;

    @ExcelProperty("分段序号")
    private Integer part;

    @ExcelProperty("内容")
    @ColumnWidth(100)
    private String content;
}
