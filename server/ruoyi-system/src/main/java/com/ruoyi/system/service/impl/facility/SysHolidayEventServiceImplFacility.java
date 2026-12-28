package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.date.ChineseDate;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.enums.DeleteFlag;
import com.ruoyi.common.enums.HolidayEventType;
import lombok.experimental.UtilityClass;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.ruoyi.common.enums.HolidayEventType.*;
import static java.time.DayOfWeek.*;
import static java.time.Month.*;
import static java.time.temporal.TemporalAdjusters.dayOfWeekInMonth;
import static java.util.Map.entry;

/** 根据公历日期计算节日、纪念日和节气，构造日历事件。 */
@UtilityClass
public class SysHolidayEventServiceImplFacility {
    /** 按公历月日索引的固定节日名称。 */
    private static final Map<MonthDay, String> SOLAR_DAYS = Map.ofEntries(
            entry(MonthDay.of(1, 1), "元旦"), entry(MonthDay.of(2, 14), "情人节"),
            entry(MonthDay.of(3, 8), "妇女节"), entry(MonthDay.of(3, 12), "植树节"),
            entry(MonthDay.of(4, 1), "愚人节"), entry(MonthDay.of(5, 1), "劳动节"),
            entry(MonthDay.of(6, 1), "儿童节"), entry(MonthDay.of(9, 10), "教师节"),
            entry(MonthDay.of(10, 1), "国庆节"), entry(MonthDay.of(10, 31), "万圣夜"),
            entry(MonthDay.of(11, 1), "万圣节"), entry(MonthDay.of(12, 24), "平安夜"),
            entry(MonthDay.of(12, 25), "圣诞节"), entry(MonthDay.of(12, 31), "跨年夜"));

    /** 按公历月日索引的纪念日名称。 */
    private static final Map<MonthDay, String> MEMORIAL_DAYS = Map.of(
            MonthDay.of(4, 22), "世界地球日", MonthDay.of(5, 4), "青年节",
            MonthDay.of(5, 12), "护士节", MonthDay.of(6, 5), "世界环境日",
            MonthDay.of(7, 1), "建党节", MonthDay.of(8, 1), "建军节");

    /** 按农历月日索引的传统节日名称。 */
    private static final Map<MonthDay, String> LUNAR_DAYS = Map.ofEntries(
            entry(MonthDay.of(1, 1), "春节"), entry(MonthDay.of(1, 15), "元宵节"),
            entry(MonthDay.of(2, 2), "龙抬头"), entry(MonthDay.of(5, 5), "端午节"),
            entry(MonthDay.of(7, 7), "七夕节"), entry(MonthDay.of(7, 15), "中元节"),
            entry(MonthDay.of(8, 15), "中秋节"), entry(MonthDay.of(9, 9), "重阳节"),
            entry(MonthDay.of(12, 8), "腊八节"), entry(MonthDay.of(12, 23), "北方小年"),
            entry(MonthDay.of(12, 24), "南方小年"));

    /**
     * 根据公历日期计算当天的公历节日、纪念日、传统节日及节气。
     *
     * @param row 带编号和公历日期的日历记录
     * @return 当天的历法事件，允许同日有多个事件
     */
    public List<SysHolidayEvent> calendarEvents(SysHoliday row) {
        ArrayList<SysHolidayEvent> events = new ArrayList<SysHolidayEvent>();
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

    /**
     * 将名称非空白的历法事件追加到当天的明细中。
     *
     * @param events 当天的事件列表
     * @param id 日期记录编号
     * @param type 事件类型
     * @param name 候选事件名称，空白时忽略
     */
    private void add(List<SysHolidayEvent> events, String id, HolidayEventType type, String name) {
        if (name != null && !name.isBlank()) {
            events.add(event(id, type.getValue(), name));
        }
    }

    /**
     * 创建有效的日历事件并去除名称两端的空白。
     *
     * @param holidayId 日期记录编号
     * @param type 事件类型编码
     * @param name 原始名称
     * @return 待保存的日历事件
     */
    public SysHolidayEvent event(String holidayId, int type, String name) {
        SysHolidayEvent row = new SysHolidayEvent().setSysHolidayId(holidayId).setEventType(type)
                .setEventName(name.strip());
        row.setDelFlag(DeleteFlag.ACTIVE.getValue());
        return row;
    }
}
