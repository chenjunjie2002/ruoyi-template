package com.ruoyi.common.core.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/**
 * 仅包含允许用户传入的变更查询条件。数据范围由服务端另行计算。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysChangeLogQueryDto extends BasePageDto {
    @Size(max = 32)
    private String sourceKey;
    @Size(max = 32)
    private String actionKey;
    @Size(max = 64)
    private String actorName;
    private String actorId;
    @Size(max = 32)
    private String objectType;
    private String objectId;
    @Size(max = 128)
    private String objectName;
    @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9]{0,63}")
    private String fieldKey;
    @Pattern(regexp = "[0-9]{1,32}")
    private String eventId;
    /**
     * 按操作编号检索批次，eventId 仅用于展开已选事件。
     */
    @Pattern(regexp = "[0-9]{1,32}")
    private String operationId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
