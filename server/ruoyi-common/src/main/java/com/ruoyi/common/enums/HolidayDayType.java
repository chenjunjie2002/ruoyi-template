package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum HolidayDayType implements IEnums<String, Integer> {
    WORKDAY("工作日", 0),
    WEEKEND("周末休息", 1),
    HOLIDAY("放假", 2),
    MAKEUP_WORKDAY("调休上班", 3);

    private final String label;
    private final Integer value;
}
