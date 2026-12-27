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

/** 变更记录筛选条件。数据范围由服务端确定，每页最多返回 100 条。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysChangeLogQueryDto extends BasePageDto {
    /**
     * 发起功能标识，取自变更选项 sources
     *
     * @see com.ruoyi.common.enums.ChangeSource
     */
    @Size(max = 32)
    private String sourceKey;
    /**
     * 变更动作标识，取自变更选项 actions
     *
     * @see com.ruoyi.common.enums.ChangeAction
     */
    @Size(max = 32)
    private String actionKey;
    /** 操作人账号关键字 */
    @Size(max = 64)
    private String actorName;
    /** 操作人用户编号 */
    private String actorId;
    /**
     * 发生变更的业务对象类型，取自变更选项 objects
     *
     * @see com.ruoyi.common.enums.ChangeObjectType
     */
    @Size(max = 32)
    private String objectType;
    /** 业务记录编号，传入时必须同时指定 objectType */
    private String objectId;
    /** 变更发生时的业务记录名称关键字 */
    @Size(max = 128)
    private String objectName;
    /** 变更字段标识，取自变更选项 fields */
    @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9]{0,63}")
    private String fieldKey;
    /** 展开指定事件的记录和字段明细，按批次检索请使用 operationId */
    @Pattern(regexp = "[0-9]{1,32}")
    private String eventId;
    /** 按操作编号检索批次，eventId 仅用于展开已选事件。 */
    @Pattern(regexp = "[0-9]{1,32}")
    private String operationId;
    /** 变更起始时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    /** 变更截止时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
