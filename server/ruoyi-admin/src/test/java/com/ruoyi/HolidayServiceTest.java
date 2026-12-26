package com.ruoyi;

import com.ruoyi.common.core.domain.converter.SysHolidayConverter;
import com.ruoyi.common.core.domain.entity.SysHoliday;
import com.ruoyi.common.core.domain.entity.SysHolidayEvent;
import com.ruoyi.common.core.domain.pojo.HolidaySchedulePojo;
import com.ruoyi.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.ruoyi.common.constant.HolidayConstants.*;
import static com.ruoyi.common.enums.ErrorCodeEnums.HOLIDAY_INVALID;
import static com.ruoyi.common.enums.HolidayDayType.*;
import static com.ruoyi.common.enums.HolidayEventType.SOLAR_TERM;
import static com.ruoyi.system.service.impl.facility.SysHolidayEventServiceImplFacility.calendarEvents;
import static com.ruoyi.system.service.impl.facility.SysHolidayServiceImplFacility.checkCalendar;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HolidayServiceTest {
    @Test
    void statusAndWeekendAreIndependentAndEqualStatusesCanRepeat() {
        var off = new HolidaySchedulePojo.Day("2023-12-31", "元旦", true);
        var work = new HolidaySchedulePojo.Day("2024-02-04", "春节", false);
        var input = new HolidaySchedulePojo(2024, List.of(work, off, work));
        checkCalendar(2024, input);
        var rows = SysHolidayConverter.holidaySchedulePojoToSysHoliday(input, List.of(), LocalDateTime.now());
        assertThat(rows).hasSize(367);
        assertThat(rows.getFirst().getDayType()).isEqualTo(HOLIDAY.getValue());
        assertThat(rows.get(35).getDayType()).isEqualTo(MAKEUP_WORKDAY.getValue());
        assertThat(rows.get(35).getIsWeekend()).isTrue();
        assertThat(rows.get(60).getHolidayDate()).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(rows.get(60).getDayType()).isEqualTo(WORKDAY.getValue());
        assertThat(rows.get(62).getDayType()).isEqualTo(WEEKEND.getValue());
    }

    @Test
    void lunarDatesMovableFeastsAndTermsCanCoincide() {
        assertThat(names("2020-10-01")).containsExactlyInAnyOrder("国庆节", "中秋节");
        assertThat(names("2024-05-12")).containsExactlyInAnyOrder("母亲节", "护士节");
        assertThat(names("2026-02-16")).contains("除夕");
        assertThat(names("2026-02-17")).contains("春节");
        assertThat(names("2024-06-16")).contains("父亲节");
        assertThat(names("2024-11-28")).contains("感恩节");
        assertThat(names("2026-12-22")).contains("冬至");
        assertThat(names("2024-04-04")).contains("清明");
    }

    @Test
    void everySupportedCalendarHasAllTermsAndDoesNotRepeatLeapMonthFestivals() {
        for (int year = FIRST_YEAR; year <= 2027; year++) {
            var events = SysHolidayConverter.localDays(year).stream().flatMap(day -> calendarEvents(day).stream()).toList();
            assertThat(events).filteredOn(event -> SOLAR_TERM.getValue().equals(event.getEventType()))
                    .extracting(SysHolidayEvent::getEventName).hasSize(SOLAR_TERMS_PER_YEAR).doesNotHaveDuplicates();
            assertThat(events).filteredOn(event -> "端午节".equals(event.getEventName())).hasSize(1);
            assertThat(events).filteredOn(event -> "中秋节".equals(event.getEventName())).hasSize(1);
        }
    }

    private List<String> names(String date) {
        return calendarEvents(new SysHoliday().setHolidayDate(LocalDate.parse(date))).stream()
                .map(SysHolidayEvent::getEventName).toList();
    }

    @Test
    void rejectsMalformedSchedulesAndConflictingStatuses() {
        var off = new HolidaySchedulePojo.Day("2022-12-31", "元旦", true);
        var work = new HolidaySchedulePojo.Day("2023-01-28", "春节", false);
        for (var bad : List.of(new HolidaySchedulePojo(2022, List.of(off)),
                new HolidaySchedulePojo(2023, List.of(off)),
                new HolidaySchedulePojo(2023, List.of()),
                new HolidaySchedulePojo(2023, List.of(work, new HolidaySchedulePojo.Day(work.getDate(), "春节", true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2022-11-30", "元旦", true), work)),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-01-01", "长".repeat(MAX_NAME_LENGTH + 1), true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-01-01", "春节、", true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-02-29", "春节", true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-01-01", "元旦", null))))) {
            assertThatThrownBy(() -> checkCalendar(2023, bad)).isInstanceOfSatisfying(ServiceException.class,
                    ex -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_INVALID.getValue()));
        }
    }
}
