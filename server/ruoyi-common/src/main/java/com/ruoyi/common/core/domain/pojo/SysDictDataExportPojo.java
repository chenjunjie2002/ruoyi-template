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
public class SysDictDataExportPojo {
    @ExcelProperty("字典编码")
    private String dictCode;

    @ExcelProperty("字典排序")
    private Long dictSort;

    @ExcelProperty("字典标签")
    private String dictLabel;

    @ExcelProperty("字典键值")
    private String dictValue;

    @ExcelProperty("字典类型")
    private String dictType;

    @ExcelProperty("是否默认")
    private String isDefault;

    @ExcelProperty("状态")
    private String status;
}
