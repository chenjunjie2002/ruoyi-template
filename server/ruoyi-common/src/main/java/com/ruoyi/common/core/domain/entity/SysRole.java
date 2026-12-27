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
     * 角色数据范围
     *
     * @see com.ruoyi.common.enums.DataScopeType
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
     * 角色状态
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "角色状态（0正常 1停用）最大长度要小于 1")
    @NotBlank(message = "角色状态（0正常 1停用）不能为空")
    private String status;

    /** 查询用户可选角色时标记该用户是否已获授权 */
    @TableField(exist = false)
    private boolean flag;

    /** 授权的菜单编号列表 */
    @TableField(exist = false)
    private String[] menuIds;

    /** 自定义数据范围所选部门的编号列表 */
    @TableField(exist = false)
    private String[] deptIds;

    /** 当前角色拥有的权限标识集合 */
    @TableField(exist = false)
    private Set<String> permissions;

    /**
     * 仅指定角色编号，供按主键查询或更新时使用。
     *
     * @param id 角色编号
     */
    public SysRole(String id) {
        this.id = id;
    }

    /**
     * 判断当前角色是否为内置管理员角色。
     *
     * @return 角色编号为管理员角色编号时返回 true
     */
    public boolean isAdmin() {
        return isAdmin(id);
    }

    /**
     * 按角色编号识别内置管理员角色。
     *
     * @param id 待判断的角色编号
     * @return 编号与内置管理员角色一致时返回 true
     */
    public static boolean isAdmin(String id) {
        return UserConstants.ADMIN_ROLE_ID.equals(id);
    }

    /** 角色编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 角色名称对应的数据库列名 */
    public static final String COL_ROLE_NAME = "role_name";
    /** 角色权限字符串对应的数据库列名 */
    public static final String COL_ROLE_KEY = "role_key";
    /** 显示顺序对应的数据库列名 */
    public static final String COL_ROLE_SORT = "role_sort";
    /** 数据范围对应的数据库列名 */
    public static final String COL_DATA_SCOPE = "data_scope";
    /** 菜单树选择项是否关联显示对应的数据库列名 */
    public static final String COL_MENU_CHECK_STRICTLY = "menu_check_strictly";
    /** 部门树选择项是否关联显示对应的数据库列名 */
    public static final String COL_DEPT_CHECK_STRICTLY = "dept_check_strictly";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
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
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
}