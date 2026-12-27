package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.enums.HolidayDayType;
import com.ruoyi.common.enums.HolidayEventType;
import lombok.experimental.UtilityClass;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.HolidayConstants.*;
import static com.ruoyi.common.enums.HolidayDayType.*;

@UtilityClass
public class SysHolidayConverter {
    public List<SysHoliday> localDays(int year) {
        ArrayList<SysHoliday> days = new ArrayList<SysHoliday>();
        Year calendar = Year.of(year);
        for (int i = 1; i <= calendar.length(); i++) {
            LocalDate date = calendar.atDay(i);
            days.add(day(year, date, isWeekend(date) ? WEEKEND : WORKDAY));
        }
        return days;
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    private SysHoliday day(int year, LocalDate date, HolidayDayType type) {
        SysHoliday row = new SysHoliday().setScheduleYear(year).setHolidayDate(date).setDayType(type.getValue())
                .setIsWeekend(isWeekend(date));
        row.setVersion(0);
        row.setDelFlag(Constants.NOT_DELETED);
        return row;
    }

    /** 同一日期只覆盖一次出勤状态。公告中的各个名称分别写入明细。 */
    public List<SysHoliday> holidaySchedulePojoToSysHoliday(HolidaySchedulePojo calendar,
                                                          List<SysHoliday> previous, LocalDateTime syncedAt) {
        int year = calendar.getYear();
        TreeMap<LocalDate, SysHoliday> schedule = new TreeMap<LocalDate, SysHoliday>();
        localDays(year).forEach((SysHoliday row) -> schedule.put(row.getHolidayDate(), row));
        for (HolidaySchedulePojo.Day entry : calendar.getDays()) {
            LocalDate date = LocalDate.parse(entry.getDate());
            schedule.put(date, day(year, date, entry.getIsOffDay() ? HOLIDAY : MAKEUP_WORKDAY));
        }
        for (SysHoliday old : previous) {
            SysHoliday current = schedule.get(old.getHolidayDate());
            if (current != null) {
                current.setId(old.getId());
            } else if (Constants.NOT_DELETED.equals(old.getDelFlag())) {
                // 公告撤回上年十二月的安排，不改变原年度的记录。
                old.setDelFlag(Constants.DELETED);
                schedule.put(old.getHolidayDate(), old);
            }
        }
        schedule.values().forEach((SysHoliday row) -> row.setSyncedAt(syncedAt));
        return List.copyOf(schedule.values());
    }

    /** rows 先按日期再按公告年度排列，次年的元旦安排只覆盖出勤状态和公告名称。 */
    public HolidayCalendarVo sysHolidayToHolidayCalendarVo(int year, List<SysHoliday> rows, List<SysHolidayEvent> events) {
        Map<String, List<SysHolidayEvent>> byDay = events.stream().collect(Collectors.groupingBy(SysHolidayEvent::getSysHolidayId));
        TreeMap<LocalDate, HolidayCalendarVo.Day> days = new TreeMap<LocalDate, HolidayCalendarVo.Day>();
        HolidayCalendarVo result = new HolidayCalendarVo().setYear(year);
        for (SysHoliday row : rows) {
            LocalDate date = row.getHolidayDate();
            HolidayCalendarVo.Day value = days.computeIfAbsent(date, (LocalDate key) -> new HolidayCalendarVo.Day()
                    .setDate(key.toString()).setWeekend(row.getIsWeekend()).setEvents(new ArrayList<HolidayCalendarVo.Event>()));
            List<HolidayCalendarVo.Event> names = value.getEvents();
            if (row.getScheduleYear() != year) {
                names.removeIf((HolidayCalendarVo.Event e) -> HolidayEventType.isAnnouncement(e.getType()));
            } else if (result.getSyncedAt() == null && row.getSyncedAt() != null) {
                result.setSyncedAt(row.getSyncedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            }
            value.setDayType(row.getDayType());
            for (SysHolidayEvent event : byDay.getOrDefault(row.getId(), List.of())) {
                names.add(SysHolidayEventConverter.sysHolidayEventToHolidayCalendarVo(event));
            }
        }
        return result.setDays(List.copyOf(days.values()));
    }
}
