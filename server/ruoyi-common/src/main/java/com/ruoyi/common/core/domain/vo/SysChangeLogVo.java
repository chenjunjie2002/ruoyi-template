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

/** 变更摘要或展开后的记录明细。受限删除事件仅返回操作人、时间和动作。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SysChangeLogVo {
    /**
     * 变更事件编号，用于展开明细，受限删除记录不返回此字段
     *
     * @NotNull
     */
    private String eventId;
    /**
     * 操作人用户编号
     *
     * @NotNull
     */
    private String actorId;
    /**
     * 操作人账号
     *
     * @required
     * @NotNull
     */
    private String actorName;
    /**
     * 变更发生时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    /**
     * 发起功能名称
     *
     * @NotNull
     */
    private String sourceName;
    /**
     * 变更动作名称
     *
     * @required
     * @NotNull
     */
    private String actionName;
    /**
     * 发生变更的业务对象类型，取自变更选项 objects
     *
     * @NotNull
     * @see com.ruoyi.common.enums.ChangeObjectType
     */
    private String objectType;
    /**
     * 发生变更的业务记录编号
     *
     * @NotNull
     */
    private String objectId;
    /**
     * 变更发生时的业务记录名称
     *
     * @NotNull
     */
    private String objectName;
    /**
     * 事件中可见的去重业务记录数
     *
     * @NotNull
     */
    private Long recordCount;
    /**
     * 字段变更明细，按事件编号展开时返回
     *
     * @NotNull
     */
    private List<FieldChange> fields;

    /**
     * 内部用于解析发起功能名称的标识，不对外返回
     *
     * @see com.ruoyi.common.enums.ChangeSource
     */
    @JsonIgnore
    private String sourceKey;
    /**
     * 内部用于解析变更动作名称的标识，不对外返回
     *
     * @see com.ruoyi.common.enums.ChangeAction
     */
    @JsonIgnore
    private String actionKey;
    /** 服务端解析字段差异使用的原始内容，不对外返回 */
    @JsonIgnore
    private String payload;

    /** 单个业务字段的变更前后值及脱敏标记。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class FieldChange {
        /**
         * 业务字段标识
         *
         * @required
         * @NotNull
         */
        private String key;
        /**
         * 变更字段的显示名称
         *
         * @required
         * @NotNull
         */
        private String label;
        /**
         * 变更前的显示值，可为空
         *
         * @required
         * @Nullable
         */
        private String beforeValue;
        /**
         * 变更后的显示值，可为空
         *
         * @required
         * @Nullable
         */
        private String afterValue;
        /**
         * 前后值是否经过脱敏
         *
         * @required
         * @NotNull
         */
        private boolean masked;
    }
}
