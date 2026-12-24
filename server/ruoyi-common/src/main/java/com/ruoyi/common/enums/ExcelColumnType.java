package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Excel 单元格类型。 */
@Getter
@AllArgsConstructor
public enum ExcelColumnType implements IEnums<String, Integer> {
    NUMERIC("数值", 0),
    STRING("字符串", 1),
    IMAGE("图片", 2),
    TEXT("文本", 3);

    private final String label;
    private final Integer value;
}
