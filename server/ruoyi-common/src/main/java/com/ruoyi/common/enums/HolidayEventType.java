package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 日历事件类型。同一天可同时包含公告安排、节日和节气。 */
@Getter
@AllArgsConstructor
public enum HolidayEventType implements IEnums<String, Integer> {
    /** 法定放假（0） */
    PUBLIC_HOLIDAY("法定放假", 0),
    /** 传统节日（1） */
    TRADITIONAL("传统节日", 1),
    /** 公历节日（2） */
    SOLAR("公历节日", 2),
    /** 节气（3） */
    SOLAR_TERM("节气", 3),
    /** 纪念日（4） */
    MEMORIAL("纪念日", 4),
    /** 自定义节日（5） */
    CUSTOM("自定义节日", 5),
    /** 调休上班（6） */
    MAKEUP("调休上班", 6);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final Integer value;

    /**
     * 判断事件是否来自放假调休公告。
     *
     * @param value 日历事件类型代码
     * @return 法定放假或调休上班时返回 true
     */
    public static boolean isAnnouncement(Integer value) {
        return PUBLIC_HOLIDAY.value.equals(value) || MAKEUP.value.equals(value);
    }
}
