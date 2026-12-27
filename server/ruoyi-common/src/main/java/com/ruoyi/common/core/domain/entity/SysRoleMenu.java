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
 * 角色和菜单关联表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_role_menu`")
public class SysRoleMenu extends BaseEntity {
    /**
     * 角色ID，关联 sys_role.id
     */
    @TableField("sys_role_id")
    @Size(max = 32, message = "角色ID，关联 sys_role.id最大长度要小于 32")
    @NotBlank(message = "角色ID，关联 sys_role.id不能为空")
    private String sysRoleId;

    /**
     * 菜单ID，关联 sys_menu.id
     */
    @TableField("sys_menu_id")
    @Size(max = 32, message = "菜单ID，关联 sys_menu.id最大长度要小于 32")
    @NotBlank(message = "菜单ID，关联 sys_menu.id不能为空")
    private String sysMenuId;

    /** 角色编号对应的数据库列名 */
    public static final String COL_SYS_ROLE_ID = "sys_role_id";
    /** 菜单编号对应的数据库列名 */
    public static final String COL_SYS_MENU_ID = "sys_menu_id";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
}