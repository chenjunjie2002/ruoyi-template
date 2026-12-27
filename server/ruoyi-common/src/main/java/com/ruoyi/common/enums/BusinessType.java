package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 业务操作类型。 */
@Getter
@AllArgsConstructor
public enum BusinessType implements IEnums<String, Integer> {
    /** 其它（0） */
    OTHER("其它", 0),
    /** 新增（1） */
    INSERT("新增", 1),
    /** 修改（2） */
    UPDATE("修改", 2),
    /** 删除（3） */
    DELETE("删除", 3),
    /** 授权（4） */
    GRANT("授权", 4),
    /** 导出（5） */
    EXPORT("导出", 5),
    /** 导入（6） */
    IMPORT("导入", 6),
    /** 强退（7） */
    FORCE("强退", 7),
    /** 清空数据（9） */
    CLEAN("清空数据", 9);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final Integer value;
}
