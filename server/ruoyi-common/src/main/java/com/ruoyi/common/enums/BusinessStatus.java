package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 操作状态。
 */
@Getter
@AllArgsConstructor
public enum BusinessStatus implements IEnums<String, Integer> {
    SUCCESS("成功", 0),
    FAIL("失败", 1);

    private final String label;
    private final Integer value;
}
