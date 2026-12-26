package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 操作人类别。
 */
@Getter
@AllArgsConstructor
public enum OperatorType implements IEnums<String, Integer> {
    OTHER("其它", 0),
    MANAGE("后台用户", 1),
    MOBILE("手机端用户", 2),
    JOB("定时任务", 3);

    private final String label;
    private final Integer value;
}
