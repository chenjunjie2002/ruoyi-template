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
import static com.ruoyi.common.enums.ErrorCodeEnums.HOLIDAY_INVALID;
import static com.ruoyi.common.enums.ErrorCodeEnums.HOLIDAY_YEAR_INVALID;

@UtilityClass
public class SysHolidayServiceImplFacility {
    public void checkYear(int year) {
        if (year < FIRST_YEAR || year > Year.now(TIME_ZONE).getValue() + 1) {
            throw new ServiceException(HOLIDAY_YEAR_INVALID);
        }
    }

    public void checkCalendar(int year, HolidaySchedulePojo calendar) {
        if (calendar == null || !Integer.valueOf(year).equals(calendar.getYear())
                || calendar.getDays() == null || calendar.getDays().isEmpty()) {
            throw new ServiceException(HOLIDAY_INVALID);
        }
        var dates = new HashMap<LocalDate, Boolean>();
        for (var day : calendar.getDays()) {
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
        if (dates.keySet().stream().noneMatch(date -> date.getYear() == year)) {
            throw new ServiceException(HOLIDAY_INVALID);
        }
    }

    public String[] eventNames(String name) {
        return name.split("[、，,]", -1);
    }
}
