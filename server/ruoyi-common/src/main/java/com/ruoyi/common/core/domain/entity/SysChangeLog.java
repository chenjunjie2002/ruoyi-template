package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 变更日志审计
 */
@Data
@EqualsAndHashCode(callSuper=true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_change_log`")
public class SysChangeLog extends BaseEntity implements Serializable {
    /**
     * 变更编号
     */
    @TableId(value = "change_id", type = IdType.ASSIGN_ID)
    @Size(max = 32,message = "变更编号最大长度要小于 32")
    @NotBlank(message = "变更编号不能为空")
    private String changeId;

    /**
     * 操作编号
     */
    @TableField(value = "`event_id`")
    @Size(max = 32,message = "操作编号最大长度要小于 32")
    @NotBlank(message = "操作编号不能为空")
    private String eventId;

    /**
     * 发起功能
     */
    @TableField(value = "`source_key`")
    @Size(max = 32,message = "发起功能最大长度要小于 32")
    @NotBlank(message = "发起功能不能为空")
    private String sourceKey;

    /**
     * 变更动作
     */
    @TableField(value = "`action_key`")
    @Size(max = 32,message = "变更动作最大长度要小于 32")
    @NotBlank(message = "变更动作不能为空")
    private String actionKey;

    /**
     * 操作人编号
     */
    @TableField(value = "`actor_id`")
    @JsonSerialize(using = ToStringSerializer.class)
    @NotNull(message = "操作人编号不能为null")
    private String actorId;

    /**
     * 操作账号
     */
    @TableField(value = "`actor_name`")
    @Size(max = 64,message = "操作账号最大长度要小于 64")
    @NotBlank(message = "操作账号不能为空")
    private String actorName;

    /**
     * 对象类型
     */
    @TableField(value = "`object_type`")
    @Size(max = 32,message = "对象类型最大长度要小于 32")
    @NotBlank(message = "对象类型不能为空")
    private String objectType;

    /**
     * 记录编号
     */
    @TableField(value = "`object_id`")
    @JsonSerialize(using = ToStringSerializer.class)
    @NotNull(message = "记录编号不能为null")
    private String objectId;

    /**
     * 操作时的记录名称
     */
    @TableField(value = "`object_name`")
    @Size(max = 128,message = "操作时的记录名称最大长度要小于 128")
    @NotBlank(message = "操作时的记录名称不能为空")
    private String objectName;

    /**
     * 变更时用户所属部门
     */
    @TableField(value = "`dept_id`")
    @JsonSerialize(using = ToStringSerializer.class)
    private String deptId;

    /**
     * 授权关系涉及的角色编号
     */
    @TableField(value = "`linked_role_id`")
    @JsonSerialize(using = ToStringSerializer.class)
    private String linkedRoleId;

    /**
     * 字段差异，按字段标识保存变更前后的值
     */
    @TableField(value = "`changes`")
    @NotBlank(message = "字段差异，按字段标识保存变更前后的值不能为空")
    private String changes;

    public static final String COL_CHANGE_ID = "change_id";

    public static final String COL_EVENT_ID = "event_id";

    public static final String COL_SOURCE_KEY = "source_key";

    public static final String COL_ACTION_KEY = "action_key";

    public static final String COL_ACTOR_ID = "actor_id";

    public static final String COL_ACTOR_NAME = "actor_name";

    public static final String COL_OBJECT_TYPE = "object_type";

    public static final String COL_OBJECT_ID = "object_id";

    public static final String COL_OBJECT_NAME = "object_name";

    public static final String COL_DEPT_ID = "dept_id";

    public static final String COL_LINKED_ROLE_ID = "linked_role_id";

    public static final String COL_CREATE_BY = "create_by";

    public static final String COL_CREATE_TIME = "create_time";

    public static final String COL_UPDATE_BY = "update_by";

    public static final String COL_UPDATE_TIME = "update_time";

    public static final String COL_REMARK = "remark";

    public static final String COL_DEL_FLAG = "del_flag";

    public static final String COL_CHANGES = "changes";
}