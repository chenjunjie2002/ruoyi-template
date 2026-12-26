package com.ruoyi.common.core.domain.pojo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/**
 * 外部年度公告，仅用于接收放假和补班信息。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@JsonIgnoreProperties(ignoreUnknown = true)
public class HolidaySchedulePojo {
    private Integer year;
    private List<Day> days;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Day {
        private String date;
        private String name;
        private Boolean isOffDay;
    }
}
