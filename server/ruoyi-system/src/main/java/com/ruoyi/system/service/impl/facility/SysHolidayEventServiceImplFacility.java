package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.date.ChineseDate;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.enums.HolidayEventType;
import lombok.experimental.UtilityClass;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.ruoyi.common.enums.HolidayEventType.*;
import static java.time.DayOfWeek.SUNDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.Month.*;
import static java.time.temporal.TemporalAdjusters.dayOfWeekInMonth;
import static java.util.Map.entry;

@UtilityClass
public class SysHolidayEventServiceImplFacility {
    private static final Map<MonthDay, String> SOLAR_DAYS = Map.ofEntries(
            entry(MonthDay.of(1, 1), "元旦"), entry(MonthDay.of(2, 14), "情人节"),
            entry(MonthDay.of(3, 8), "妇女节"), entry(MonthDay.of(3, 12), "植树节"),
            entry(MonthDay.of(4, 1), "愚人节"), entry(MonthDay.of(5, 1), "劳动节"),
            entry(MonthDay.of(6, 1), "儿童节"), entry(MonthDay.of(9, 10), "教师节"),
            entry(MonthDay.of(10, 1), "国庆节"), entry(MonthDay.of(10, 31), "万圣夜"),
            entry(MonthDay.of(11, 1), "万圣节"), entry(MonthDay.of(12, 24), "平安夜"),
            entry(MonthDay.of(12, 25), "圣诞节"), entry(MonthDay.of(12, 31), "跨年夜"));

    private static final Map<MonthDay, String> MEMORIAL_DAYS = Map.of(
            MonthDay.of(4, 22), "世界地球日", MonthDay.of(5, 4), "青年节",
            MonthDay.of(5, 12), "护士节", MonthDay.of(6, 5), "世界环境日",
            MonthDay.of(7, 1), "建党节", MonthDay.of(8, 1), "建军节");

    private static final Map<MonthDay, String> LUNAR_DAYS = Map.ofEntries(
            entry(MonthDay.of(1, 1), "春节"), entry(MonthDay.of(1, 15), "元宵节"),
            entry(MonthDay.of(2, 2), "龙抬头"), entry(MonthDay.of(5, 5), "端午节"),
            entry(MonthDay.of(7, 7), "七夕节"), entry(MonthDay.of(7, 15), "中元节"),
            entry(MonthDay.of(8, 15), "中秋节"), entry(MonthDay.of(9, 9), "重阳节"),
            entry(MonthDay.of(12, 8), "腊八节"), entry(MonthDay.of(12, 23), "北方小年"),
            entry(MonthDay.of(12, 24), "南方小年"));

    public List<SysHolidayEvent> calendarEvents(SysHoliday row) {
        var events = new ArrayList<SysHolidayEvent>();
        LocalDate date = row.getHolidayDate();
        String id = row.getId();
        MonthDay day = MonthDay.from(date);
        add(events, id, SOLAR, SOLAR_DAYS.get(day));
        add(events, id, MEMORIAL, MEMORIAL_DAYS.get(day));
        if (date.getMonth() == MAY && date.equals(date.with(dayOfWeekInMonth(2, SUNDAY)))) {
            add(events, id, SOLAR, "母亲节");
        }
        if (date.getMonth() == JUNE && date.equals(date.with(dayOfWeekInMonth(3, SUNDAY)))) {
            add(events, id, SOLAR, "父亲节");
        }
        if (date.getMonth() == NOVEMBER && date.equals(date.with(dayOfWeekInMonth(4, THURSDAY)))) {
            add(events, id, SOLAR, "感恩节");
        }
        ChineseDate lunar = new ChineseDate(date);
        add(events, id, SOLAR_TERM, lunar.getTerm());
        // 农历二月可能有三十日，不能用公历 MonthDay 构造这个日期。
        if (!lunar.isLeapMonth()) {
            if (lunar.getDay() < 30) {
                add(events, id, TRADITIONAL, LUNAR_DAYS.get(MonthDay.of(lunar.getMonth(), lunar.getDay())));
            }
            if (lunar.getMonth() == 12 && lunar.getDay() >= 29
                    && new ChineseDate(date.plusDays(1)).getDay() == 1) {
                add(events, id, TRADITIONAL, "除夕");
            }
        }
        return events;
    }

    private void add(List<SysHolidayEvent> events, String id, HolidayEventType type, String name) {
        if (name != null && !name.isBlank()) {
            events.add(event(id, type.getValue(), name));
        }
    }

    public SysHolidayEvent event(String holidayId, int type, String name) {
        var row = new SysHolidayEvent().setSysHolidayId(holidayId).setEventType(type)
                .setEventName(name.strip());
        row.setDelFlag(Constants.NOT_DELETED);
        return row;
    }
}
