package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 操作人类别。 */
@Getter
@AllArgsConstructor
public enum OperatorType implements IEnums<String, Integer> {
    /** 其它（0） */
    OTHER("其它", 0),
    /** 后台用户（1） */
    MANAGE("后台用户", 1),
    /** 手机端用户（2） */
    MOBILE("手机端用户", 2),
    /** 定时任务（3） */
    JOB("定时任务", 3);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final Integer value;
}
