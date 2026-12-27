package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Month;
import java.time.Year;
import java.util.HashMap;

import static com.ruoyi.common.constant.HolidayConstants.*;
import static com.ruoyi.common.enums.ErrorCodeEnums.*;

/** 校验年度节假日公告并拆分同日的多个事件名称。 */
@UtilityClass
public class SysHolidayServiceImplFacility {
    /**
     * 检查日历年份是否在起始年份到北京时间下一年之间。
     *
     * @param year 目标公历年份
     * @throws ServiceException 年份超出支持范围
     */
    public void checkYear(int year) {
        if (year < FIRST_YEAR || year > Year.now(TIME_ZONE).getValue() + 1) {
            throw new ServiceException(HOLIDAY_YEAR_INVALID);
        }
    }

    /**
     * 校验公告年度、日期、名称和出勤安排。允许跨至上一年十二月，同日安排须一致。
     *
     * @param year 期望的公告年度
     * @param calendar 外部服务返回的年度公告
     * @throws ServiceException 公告缺失、年份不符、事件不完整或同日安排冲突
     */
    public void checkCalendar(int year, HolidaySchedulePojo calendar) {
        if (calendar == null || !Integer.valueOf(year).equals(calendar.getYear())
                || calendar.getDays() == null || calendar.getDays().isEmpty()) {
            throw new ServiceException(HOLIDAY_INVALID);
        }
        HashMap<LocalDate, Boolean> dates = new HashMap<LocalDate, Boolean>();
        for (HolidaySchedulePojo.Day day : calendar.getDays()) {
            if (day == null || day.getDate() == null || day.getName() == null
                    || day.getName().isBlank()
                    || day.getIsOffDay() == null) {
                throw new ServiceException(HOLIDAY_INVALID);
            }
            try {
                LocalDate date = LocalDate.parse(day.getDate());
                Boolean previous = dates.putIfAbsent(date, day.getIsOffDay());
                // 元旦调休可能从前一年十二月开始。
                if ((date.getYear() != year && !(date.getYear() == year - 1 && date.getMonth() == Month.DECEMBER))
                        || (previous != null && !previous.equals(day.getIsOffDay()))) {
                    throw new ServiceException(HOLIDAY_INVALID);
                }
                for (String name : eventNames(day.getName())) {
                    if (name.isBlank() || name.length() > MAX_NAME_LENGTH) {
                        throw new ServiceException(HOLIDAY_INVALID);
                    }
                }
            } catch (DateTimeException ex) {
                throw new ServiceException(HOLIDAY_INVALID);
            }
        }
        if (dates.keySet().stream().noneMatch((LocalDate date) -> date.getYear() == year)) {
            throw new ServiceException(HOLIDAY_INVALID);
        }
    }

    /**
     * 按顿号或中英文逗号拆分同日事件，保留空项供校验。
     *
     * @param name 公告中的原始名称
     * @return 按原顺序拆分的事件名称
     */
    public String[] eventNames(String name) {
        return name.split("[、，,]", -1);
    }
}
