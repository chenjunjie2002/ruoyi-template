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
 * 角色和部门关联表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_role_dept`")
public class SysRoleDept extends BaseEntity {
    /**
     * 角色ID，关联 sys_role.id
     */
    @TableField("sys_role_id")
    @Size(max = 32, message = "角色ID，关联 sys_role.id最大长度要小于 32")
    @NotBlank(message = "角色ID，关联 sys_role.id不能为空")
    private String sysRoleId;

    /**
     * 部门ID，关联 sys_dept.id
     */
    @TableField("sys_dept_id")
    @Size(max = 32, message = "部门ID，关联 sys_dept.id最大长度要小于 32")
    @NotBlank(message = "部门ID，关联 sys_dept.id不能为空")
    private String sysDeptId;

    public static final String COL_SYS_ROLE_ID = "sys_role_id";
    public static final String COL_SYS_DEPT_ID = "sys_dept_id";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_VERSION = "version";
    public static final String COL_DEL_FLAG = "del_flag";
    public static final String COL_REMARK = "remark";
}