package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Set;

/**
 * 角色信息表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_role`")
public class SysRole extends BaseEntity {
    /**
     * 角色ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "角色ID最大长度要小于 32")
    private String id;

    /**
     * 角色名称
     */
    @TableField(value = "`role_name`")
    @Size(max = 30, message = "角色名称最大长度要小于 30")
    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    /**
     * 角色权限字符串
     */
    @TableField(value = "`role_key`")
    @Size(max = 100, message = "角色权限字符串最大长度要小于 100")
    @NotBlank(message = "角色权限字符串不能为空")
    private String roleKey;

    /**
     * 显示顺序
     */
    @TableField(value = "`role_sort`")
    @NotNull(message = "显示顺序不能为null")
    private Integer roleSort;

    /**
     * 数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限）
     */
    @TableField(value = "`data_scope`")
    @Size(max = 1, message = "数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限）最大长度要小于 1")
    private String dataScope;

    /**
     * 菜单树选择项是否关联显示
     */
    @TableField(value = "`menu_check_strictly`")
    private Boolean menuCheckStrictly;

    /**
     * 部门树选择项是否关联显示
     */
    @TableField(value = "`dept_check_strictly`")
    private Boolean deptCheckStrictly;

    /**
     * 角色状态（0正常 1停用）
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "角色状态（0正常 1停用）最大长度要小于 1")
    @NotBlank(message = "角色状态（0正常 1停用）不能为空")
    private String status;

    @TableField(exist = false)
    private boolean flag;

    @TableField(exist = false)
    private String[] menuIds;

    @TableField(exist = false)
    private String[] deptIds;

    @TableField(exist = false)
    private Set<String> permissions;

    public SysRole(String id) {
        this.id = id;
    }

    public boolean isAdmin() {
        return isAdmin(id);
    }

    public static boolean isAdmin(String id) {
        return UserConstants.ADMIN_ROLE_ID.equals(id);
    }

    public static final String COL_ID = "id";
    public static final String COL_ROLE_NAME = "role_name";
    public static final String COL_ROLE_KEY = "role_key";
    public static final String COL_ROLE_SORT = "role_sort";
    public static final String COL_DATA_SCOPE = "data_scope";
    public static final String COL_MENU_CHECK_STRICTLY = "menu_check_strictly";
    public static final String COL_DEPT_CHECK_STRICTLY = "dept_check_strictly";
    public static final String COL_STATUS = "status";
    public static final String COL_DEL_FLAG = "del_flag";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_REMARK = "remark";
    public static final String COL_VERSION = "version";
}