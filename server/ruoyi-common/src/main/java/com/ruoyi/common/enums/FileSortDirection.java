package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 文件资源列表的排序方向。 */
@Getter
@AllArgsConstructor
public enum FileSortDirection implements IEnums<String, String> {
    /** 升序（asc） */
    ASCENDING("升序", "asc"),
    /** 降序（desc） */
    DESCENDING("降序", "desc");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 文件查询的 order 参数 */
    private final String value;
}
