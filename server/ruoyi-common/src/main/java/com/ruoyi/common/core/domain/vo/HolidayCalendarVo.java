package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 按公历年返回，每日一条。未同步官方公告时 syncedAt 为空。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class HolidayCalendarVo {
    /**
     * 本次查询的公历年份
     *
     * @required
     * @NotNull
     */
    private Integer year;
    /**
     * 按日期升序排列的全年日历
     *
     * @required
     * @NotNull
     */
    private List<Day> days;
    /**
     * 最近一次同步公告的北京时间，采用 ISO 本地日期时间格式，未同步时为空
     *
     * @required
     * @Nullable
     */
    private String syncedAt;

    /** 一个公历日的出勤类型和事件。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Day {
        /**
         * 公历日期（yyyy-MM-dd）
         *
         * @required
         * @NotNull
         */
        private String date;
        /**
         * 当日的工作或休息安排
         *
         * @required
         * @NotNull
         * @see com.ruoyi.common.enums.HolidayDayType
         */
        private Integer dayType;
        /**
         * 是否为周六或周日，工作与休息以 dayType 为准
         *
         * @required
         * @NotNull
         */
        private Boolean weekend;
        /**
         * 当日节假日、节气等事件，同日可有多项
         *
         * @required
         * @NotNull
         */
        private List<Event> events;
    }

    /** 日历中的单项节日、节气或补班事件。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Event {
        /**
         * 日历事件类型
         *
         * @required
         * @NotNull
         * @see com.ruoyi.common.enums.HolidayEventType
         */
        private Integer type;
        /**
         * 节日、节气或调休事件名称
         *
         * @required
         * @NotNull
         */
        private String name;
    }
}
