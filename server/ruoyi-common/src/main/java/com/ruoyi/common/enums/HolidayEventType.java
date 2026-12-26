package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 公告的假期名称和当日节日本身可以不同。
 */
@Getter
@AllArgsConstructor
public enum HolidayEventType implements IEnums<String, Integer> {
    PUBLIC_HOLIDAY("法定放假", 0),
    TRADITIONAL("传统节日", 1),
    SOLAR("公历节日", 2),
    SOLAR_TERM("节气", 3),
    MEMORIAL("纪念日", 4),
    CUSTOM("自定义节日", 5),
    MAKEUP("调休上班", 6);

    private final String label;
    private final Integer value;

    public static boolean isAnnouncement(Integer value) {
        return PUBLIC_HOLIDAY.value.equals(value) || MAKEUP.value.equals(value);
    }
}
