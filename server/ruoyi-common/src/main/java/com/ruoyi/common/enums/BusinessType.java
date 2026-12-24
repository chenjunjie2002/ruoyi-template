package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 业务操作类型。 */
@Getter
@AllArgsConstructor
public enum BusinessType implements IEnums<String, Integer> {
    OTHER("其它", 0),
    INSERT("新增", 1),
    UPDATE("修改", 2),
    DELETE("删除", 3),
    GRANT("授权", 4),
    EXPORT("导出", 5),
    IMPORT("导入", 6),
    FORCE("强退", 7),
    GENCODE("生成代码", 8),
    CLEAN("清空数据", 9);

    private final String label;
    private final Integer value;
}
