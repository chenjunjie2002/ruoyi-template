package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 系统参数导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysConfigExportPojo {
    /** 系统参数编号 */
    @ExcelProperty("参数主键")
    private String configId;

    /** 参数名称 */
    @ExcelProperty("参数名称")
    private String configName;

    /** 参数键名 */
    @ExcelProperty("参数键名")
    private String configKey;

    /** 参数键值 */
    @ExcelProperty("参数键值")
    private String configValue;

    /**
     * 是否为系统内置参数的显示文本
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    @ExcelProperty("系统内置")
    private String configType;
}
