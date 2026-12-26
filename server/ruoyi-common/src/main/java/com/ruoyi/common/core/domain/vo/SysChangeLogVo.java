package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 受限删除事件仅返回操作人、时间和动作。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SysChangeLogVo {
    private String eventId;
    private String actorId;
    private String actorName;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    private String sourceName;
    private String actionName;
    private String objectType;
    private String objectId;
    private String objectName;
    private Long recordCount;
    private List<FieldChange> fields;

    @JsonIgnore
    private String sourceKey;
    @JsonIgnore
    private String actionKey;
    @JsonIgnore
    private String payload;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class FieldChange {
        private String key;
        private String label;
        private String beforeValue;
        private String afterValue;
        private boolean masked;
    }
}
