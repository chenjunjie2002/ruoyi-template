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
public class SysDictTypeExportPojo {
    @ExcelProperty("字典主键")
    private String dictId;

    @ExcelProperty("字典名称")
    private String dictName;

    @ExcelProperty("字典类型")
    private String dictType;

    @ExcelProperty("状态")
    private String status;
}
