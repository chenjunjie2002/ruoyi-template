package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/**
 * 按公历年返回，每日一条。未同步官方公告时 syncedAt 为空。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class HolidayCalendarVo {
    private Integer year;
    private List<Day> days;
    private String syncedAt;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Day {
        private String date;
        private Integer dayType;
        private Boolean weekend;
        private List<Event> events;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Event {
        private Integer type;
        private String name;
    }
}
