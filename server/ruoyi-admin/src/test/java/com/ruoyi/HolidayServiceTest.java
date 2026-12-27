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
import static com.ruoyi.system.service.impl.facility.SysHolidayEventServiceImplFacility.*;
import static com.ruoyi.system.service.impl.facility.SysHolidayServiceImplFacility.*;
import static org.assertj.core.api.Assertions.*;

/** 验证节假日排班解析和公历、农历及节气事件的合并规则。 */
class HolidayServiceTest {
    /** 验证调休状态与周末属性相互独立，同一天可重复声明相同状态。 */
    @Test
    void statusAndWeekendAreIndependentAndEqualStatusesCanRepeat() {
        HolidaySchedulePojo.Day off = new HolidaySchedulePojo.Day("2023-12-31", "元旦", true);
        HolidaySchedulePojo.Day work = new HolidaySchedulePojo.Day("2024-02-04", "春节", false);
        HolidaySchedulePojo input = new HolidaySchedulePojo(2024, List.of(work, off, work));
        checkCalendar(2024, input);
        List<SysHoliday> rows = SysHolidayConverter.holidaySchedulePojoToSysHoliday(input, List.of(), LocalDateTime.now());
        assertThat(rows).hasSize(367);
        assertThat(rows.getFirst().getDayType()).isEqualTo(HOLIDAY.getValue());
        assertThat(rows.get(35).getDayType()).isEqualTo(MAKEUP_WORKDAY.getValue());
        assertThat(rows.get(35).getIsWeekend()).isTrue();
        assertThat(rows.get(60).getHolidayDate()).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(rows.get(60).getDayType()).isEqualTo(WORKDAY.getValue());
        assertThat(rows.get(62).getDayType()).isEqualTo(WEEKEND.getValue());
    }

    /** 验证农历节日、浮动节日和节气可以同日出现。 */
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

    /** 核对支持年份的节气完整性并验证闰月不会重复生成节日。 */
    @Test
    void everySupportedCalendarHasAllTermsAndDoesNotRepeatLeapMonthFestivals() {
        for (int year = FIRST_YEAR; year <= 2027; year++) {
            List<SysHolidayEvent> events = SysHolidayConverter.localDays(year).stream()
                    .flatMap((SysHoliday day) -> calendarEvents(day).stream()).toList();
            assertThat(events).filteredOn((SysHolidayEvent event) -> SOLAR_TERM.getValue().equals(event.getEventType()))
                    .extracting(SysHolidayEvent::getEventName).hasSize(SOLAR_TERMS_PER_YEAR).doesNotHaveDuplicates();
            assertThat(events).filteredOn((SysHolidayEvent event) -> "端午节".equals(event.getEventName())).hasSize(1);
            assertThat(events).filteredOn((SysHolidayEvent event) -> "中秋节".equals(event.getEventName())).hasSize(1);
        }
    }

    /**
     * 计算指定公历日期包含的节日和节气名称。
     *
     * @param date 可按 ISO 本地日期解析的字符串
     * @return 当天的日历事件名称
     */
    private List<String> names(String date) {
        return calendarEvents(new SysHoliday().setHolidayDate(LocalDate.parse(date))).stream()
                .map(SysHolidayEvent::getEventName).toList();
    }

    /** 验证排班数据格式错误或状态冲突时拒绝导入。 */
    @Test
    void rejectsMalformedSchedulesAndConflictingStatuses() {
        HolidaySchedulePojo.Day off = new HolidaySchedulePojo.Day("2022-12-31", "元旦", true);
        HolidaySchedulePojo.Day work = new HolidaySchedulePojo.Day("2023-01-28", "春节", false);
        for (HolidaySchedulePojo bad : List.of(new HolidaySchedulePojo(2022, List.of(off)),
                new HolidaySchedulePojo(2023, List.of(off)),
                new HolidaySchedulePojo(2023, List.of()),
                new HolidaySchedulePojo(2023, List.of(work, new HolidaySchedulePojo.Day(work.getDate(), "春节", true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2022-11-30", "元旦", true), work)),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-01-01", "长".repeat(MAX_NAME_LENGTH + 1), true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-01-01", "春节、", true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-02-29", "春节", true))),
                new HolidaySchedulePojo(2023, List.of(new HolidaySchedulePojo.Day("2023-01-01", "元旦", null))))) {
            assertThatThrownBy(() -> checkCalendar(2023, bad)).isInstanceOfSatisfying(ServiceException.class,
                    (ServiceException ex) -> assertThat(ex.getCode()).isEqualTo(HOLIDAY_INVALID.getValue()));
        }
    }
}
