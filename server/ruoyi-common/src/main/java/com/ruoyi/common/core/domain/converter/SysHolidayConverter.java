package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import com.ruoyi.common.enums.DeleteFlag;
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

/** 生成公历日期，合并公告和事件后组装年度日历。 */
@UtilityClass
public class SysHolidayConverter {
    /**
     * 按公历顺序生成全年日期，先按星期区分工作日和周末。
     *
     * @param year 公历年份
     * @return 覆盖全年自然日的初始日历
     */
    public List<SysHoliday> localDays(int year) {
        ArrayList<SysHoliday> days = new ArrayList<SysHoliday>();
        Year calendar = Year.of(year);
        for (int i = 1; i <= calendar.length(); i++) {
            LocalDate date = calendar.atDay(i);
            days.add(day(year, date, isWeekend(date) ? WEEKEND : WORKDAY));
        }
        return days;
    }

    /**
     * 判断自然日是否为周六或周日，忽略公告调休。
     *
     * @param date 公历日期
     * @return 周六或周日返回 true
     */
    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    /**
     * 构造带初始版本和周末标记的日历记录。
     *
     * @param year 所属公告年度
     * @param date 实际公历日期，可跨年
     * @param type 当天的出勤类型
     * @return 尚未分配编号的日期记录
     */
    private SysHoliday day(int year, LocalDate date, HolidayDayType type) {
        SysHoliday row = new SysHoliday().setScheduleYear(year).setHolidayDate(date).setDayType(type.getValue())
                .setIsWeekend(isWeekend(date));
        row.setVersion(0);
        row.setDelFlag(DeleteFlag.ACTIVE.getValue());
        return row;
    }

    /**
     * 将公告合并到全年日历，同一日期沿用原编号，撤回的跨年安排标为已删除。
     *
     * @param calendar 已校验的年度公告
     * @param previous 该公告年度原有的日期记录，含已撤回的安排
     * @param syncedAt 本次同步时间
     * @return 按日期排序的待保存记录
     */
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
            } else if (DeleteFlag.ACTIVE.getValue().equals(old.getDelFlag())) {
                // 公告撤回上年十二月的安排，不改变原年度的记录。
                old.setDelFlag(DeleteFlag.DELETED.getValue());
                schedule.put(old.getHolidayDate(), old);
            }
        }
        schedule.values().forEach((SysHoliday row) -> row.setSyncedAt(syncedAt));
        return List.copyOf(schedule.values());
    }

    /**
     * 按日期合并各年度记录。次年元旦安排仅覆盖当日的出勤状态和公告名称。
     *
     * @param year 查询的公历年份
     * @param rows 先按日期再按公告年度升序排列的记录
     * @param events 按日期记录编号关联的事件明细
     * @return 有序的全年日历及本年度公告同步时间
     */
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
