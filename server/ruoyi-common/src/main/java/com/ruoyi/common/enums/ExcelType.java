package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Excel 字段导入导出范围。 */
@Getter
@AllArgsConstructor
public enum ExcelType implements IEnums<String, Integer> {
    ALL("导入导出", 0),
    EXPORT("导出", 1),
    IMPORT("导入", 2);

    private final String label;
    private final Integer value;
}
