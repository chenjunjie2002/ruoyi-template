package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 字典数据导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysDictDataExportPojo {
    /** 字典项编号 */
    @ExcelProperty("字典编码")
    private String dictCode;

    /** 字典项显示顺序，值越小越靠前 */
    @ExcelProperty("字典排序")
    private Long dictSort;

    /** 字典标签，用于显示 */
    @ExcelProperty("字典标签")
    private String dictLabel;

    /** 字典键值，用于业务取值 */
    @ExcelProperty("字典键值")
    private String dictValue;

    /** 字典类型标识，例如 sys_user_sex */
    @ExcelProperty("字典类型")
    private String dictType;

    /**
     * 是否为默认字典项的显示文本
     *
     * @see com.ruoyi.common.enums.YesNo
     */
    @ExcelProperty("是否默认")
    private String isDefault;

    /**
     * 字典项状态的显示文本
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @ExcelProperty("状态")
    private String status;
}
