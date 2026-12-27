package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 登录和操作日志的排序方向。 */
@Getter
@AllArgsConstructor
public enum LogSortDirection implements IEnums<String, String> {
    /** 升序（ascending） */
    ASCENDING("升序", "ascending"),
    /** 降序（descending） */
    DESCENDING("降序", "descending");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 日志查询的 isAsc 参数 */
    private final String value;
}
