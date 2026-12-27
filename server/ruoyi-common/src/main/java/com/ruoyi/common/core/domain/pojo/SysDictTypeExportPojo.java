package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 字典类型导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysDictTypeExportPojo {
    /** 字典类型编号 */
    @ExcelProperty("字典主键")
    private String dictId;

    /** 字典名称 */
    @ExcelProperty("字典名称")
    private String dictName;

    /** 字典类型标识，例如 sys_user_sex */
    @ExcelProperty("字典类型")
    private String dictType;

    /**
     * 字典类型状态的显示文本
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @ExcelProperty("状态")
    private String status;
}
