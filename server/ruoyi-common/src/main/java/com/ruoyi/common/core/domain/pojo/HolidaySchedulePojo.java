package com.ruoyi.common.core.domain.pojo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 外部年度公告，仅用于接收放假和补班信息。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@JsonIgnoreProperties(ignoreUnknown = true)
public class HolidaySchedulePojo {
    /** 上游公告所属的公历年份 */
    private Integer year;
    /** 公告列出的放假与补班日期，可能包含上年 12 月的跨年安排 */
    private List<Day> days;

    /** 公告中的单项放假或调休安排。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Day {
        /** 公历日期（yyyy-MM-dd） */
        private String date;
        /** 上游公告中的假期名称 */
        private String name;
        /** true 表示放假，false 表示调休上班 */
        private Boolean isOffDay;
    }
}
