package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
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
 * 用户和角色关联表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_user_role`")
public class SysUserRole extends BaseEntity {
    /**
     * 用户ID，关联 sys_user.id
     */
    @TableField("sys_user_id")
    @Size(max = 32, message = "用户ID，关联 sys_user.id最大长度要小于 32")
    @NotBlank(message = "用户ID，关联 sys_user.id不能为空")
    private String sysUserId;

    /**
     * 角色ID，关联 sys_role.id
     */
    @TableField("sys_role_id")
    @Size(max = 32, message = "角色ID，关联 sys_role.id最大长度要小于 32")
    @NotBlank(message = "角色ID，关联 sys_role.id不能为空")
    private String sysRoleId;

    public static final String COL_SYS_USER_ID = "sys_user_id";
    public static final String COL_SYS_ROLE_ID = "sys_role_id";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_VERSION = "version";
    public static final String COL_DEL_FLAG = "del_flag";
    public static final String COL_REMARK = "remark";
}