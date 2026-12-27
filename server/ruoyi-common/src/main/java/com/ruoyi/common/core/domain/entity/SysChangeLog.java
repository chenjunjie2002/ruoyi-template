package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_change_log`")
public class SysChangeLog extends BaseEntity {
    /**
     * 变更编号
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "变更编号最大长度要小于 32")
    private String id;

    /**
     * 操作编号
     */
    @TableField(value = "`event_id`")
    @Size(max = 32, message = "操作编号最大长度要小于 32")
    @NotBlank(message = "操作编号不能为空")
    private String eventId;

    /**
     * 发起功能标识，取自变更选项 sources
     *
     * @see com.ruoyi.common.enums.ChangeSource
     */
    @TableField(value = "`source_key`")
    @Size(max = 32, message = "发起功能最大长度要小于 32")
    @NotBlank(message = "发起功能不能为空")
    private String sourceKey;

    /**
     * 变更动作标识，取自变更选项 actions
     *
     * @see com.ruoyi.common.enums.ChangeAction
     */
    @TableField(value = "`action_key`")
    @Size(max = 32, message = "变更动作最大长度要小于 32")
    @NotBlank(message = "变更动作不能为空")
    private String actionKey;

    /**
     * 操作人编号，关联 sys_user.id
     */
    @TableField(value = "`sys_user_id`")
    @Size(max = 32, message = "操作人编号，关联 sys_user.id最大长度要小于 32")
    @NotBlank(message = "操作人编号，关联 sys_user.id不能为空")
    private String sysUserId;

    /**
     * 操作账号
     */
    @TableField(value = "`actor_name`")
    @Size(max = 64, message = "操作账号最大长度要小于 64")
    @NotBlank(message = "操作账号不能为空")
    private String actorName;

    /**
     * 发生变更的业务对象类型，取自变更选项 objects
     *
     * @see com.ruoyi.common.enums.ChangeObjectType
     */
    @TableField(value = "`object_type`")
    @Size(max = 32, message = "对象类型最大长度要小于 32")
    @NotBlank(message = "对象类型不能为空")
    private String objectType;

    /**
     * 记录编号
     */
    @TableField(value = "`object_id`")
    @Size(max = 32, message = "记录编号最大长度要小于 32")
    @NotBlank(message = "记录编号不能为空")
    private String objectId;

    /**
     * 操作时的记录名称
     */
    @TableField(value = "`object_name`")
    @Size(max = 128, message = "操作时的记录名称最大长度要小于 128")
    @NotBlank(message = "操作时的记录名称不能为空")
    private String objectName;

    /**
     * 变更时用户所属部门，关联 sys_dept.id
     */
    @TableField(value = "`sys_dept_id`")
    @Size(max = 32, message = "变更时用户所属部门，关联 sys_dept.id最大长度要小于 32")
    private String sysDeptId;

    /**
     * 授权关系涉及的角色编号，关联 sys_role.id
     */
    @TableField(value = "`sys_role_id`")
    @Size(max = 32, message = "授权关系涉及的角色编号，关联 sys_role.id最大长度要小于 32")
    private String sysRoleId;

    /**
     * 字段差异，按字段标识保存变更前后的值
     */
    @TableField(value = "`changes`")
    @NotBlank(message = "字段差异，按字段标识保存变更前后的值不能为空")
    private String changes;

    /** 变更编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 操作编号对应的数据库列名 */
    public static final String COL_EVENT_ID = "event_id";
    /** 发起功能对应的数据库列名 */
    public static final String COL_SOURCE_KEY = "source_key";
    /** 变更动作对应的数据库列名 */
    public static final String COL_ACTION_KEY = "action_key";
    /** 操作人编号对应的数据库列名 */
    public static final String COL_SYS_USER_ID = "sys_user_id";
    /** 操作账号对应的数据库列名 */
    public static final String COL_ACTOR_NAME = "actor_name";
    /** 对象类型对应的数据库列名 */
    public static final String COL_OBJECT_TYPE = "object_type";
    /** 记录编号对应的数据库列名 */
    public static final String COL_OBJECT_ID = "object_id";
    /** 操作时的记录名称对应的数据库列名 */
    public static final String COL_OBJECT_NAME = "object_name";
    /** 变更时用户所属部门对应的数据库列名 */
    public static final String COL_SYS_DEPT_ID = "sys_dept_id";
    /** 授权关系涉及的角色编号对应的数据库列名 */
    public static final String COL_SYS_ROLE_ID = "sys_role_id";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 字段差异对应的数据库列名 */
    public static final String COL_CHANGES = "changes";
}