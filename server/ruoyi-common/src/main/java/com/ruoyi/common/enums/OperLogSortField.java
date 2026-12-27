package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 操作日志列表与导出支持的排序字段。 */
@Getter
@AllArgsConstructor
public enum OperLogSortField implements IEnums<String, String> {
    /** 操作人（operName） */
    OPER_NAME("操作人", "operName"),
    /** 耗时（毫秒）（costTime） */
    COST_TIME("耗时（毫秒）", "costTime"),
    /** 操作时间（operTime） */
    OPER_TIME("操作时间", "operTime");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 操作日志的 orderByColumn 参数 */
    private final String value;
}
