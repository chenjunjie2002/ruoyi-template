package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 日期的工作或休息属性，包含法定放假和周末补班。 */
@Getter
@AllArgsConstructor
public enum HolidayDayType implements IEnums<String, Integer> {
    /** 工作日（0） */
    WORKDAY("工作日", 0),
    /** 周末休息（1） */
    WEEKEND("周末休息", 1),
    /** 放假（2） */
    HOLIDAY("放假", 2),
    /** 调休上班（3） */
    MAKEUP_WORKDAY("调休上班", 3);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final Integer value;
}
