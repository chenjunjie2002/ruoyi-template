package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 操作状态。 */
@Getter
@AllArgsConstructor
public enum BusinessStatus implements IEnums<String, Integer> {
    /** 成功（0） */
    SUCCESS("成功", 0),
    /** 失败（1） */
    FAIL("失败", 1);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final Integer value;
}
