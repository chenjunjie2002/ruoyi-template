package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 前端字典标签选择器提供的样式。 */
@Getter
@AllArgsConstructor
public enum DictListClass implements IEnums<String, String> {
    /** 默认（default） */
    DEFAULT("默认", "default"),
    /** 主要（primary） */
    PRIMARY("主要", "primary"),
    /** 成功（success） */
    SUCCESS("成功", "success"),
    /** 信息（info） */
    INFO("信息", "info"),
    /** 警告（warning） */
    WARNING("警告", "warning"),
    /** 危险（danger） */
    DANGER("危险", "danger");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 前端标签样式名 */
    private final String value;
}
