package com.ruoyi.common.constant;

import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.Set;

/** 变更审计的稳定标识和显示名称。历史记录保存字段标识，三端统一取这里的中文名。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ChangeLogConstants {
    public static final String EVENT_ATTRIBUTE = ChangeLogConstants.class.getName() + ".eventId";
    public static final String USER = "user";
    public static final String ROLE = "role";
    public static final String CREATE = "create";
    public static final String UPDATE = "update";
    public static final String DELETE = "delete";
    public static final String CHANGE_STATUS = "status";
    public static final String RESET_PASSWORD = "resetPassword";
    public static final String GRANT = "grant";
    public static final String REVOKE = "revoke";
    public static final String SCOPE = "scope";
    public static final String IMPORT = "import";
    public static final String USER_QUERY = "system:user:query";
    public static final String ROLE_QUERY = "system:role:query";
    public static final String DELETED_DETAIL = "monitor:changelog:deleted";

    public static final Map<String, String> OBJECTS = Map.of(USER, "用户", ROLE, "角色");
    public static final Map<String, String> SOURCES = Map.of(USER, "用户管理", ROLE, "角色管理");
    public static final Map<String, String> ACTIONS = Map.of(
            CREATE, "新增", UPDATE, "修改", DELETE, "删除", CHANGE_STATUS, "状态修改",
            RESET_PASSWORD, "重置密码", GRANT, "授权", REVOKE, "取消授权", SCOPE, "数据权限", IMPORT, "导入");

    /** 业务代码与当时的中文含义一同保留，调用方始终能读取原始代码。 */
    public static final Map<String, Map<String, String>> VALUE_LABELS = Map.of(
            SysUser.Fields.userType, Map.of("00", "系统用户"),
            SysUser.Fields.sex, Map.of("0", "男", "1", "女", "2", "未知"),
            SysUser.Fields.status, Map.of(UserConstants.NORMAL, "正常", UserConstants.USER_DISABLE, "停用"),
            SysRole.Fields.menuCheckStrictly, Map.of("1", "是", "0", "否", "true", "是", "false", "否"),
            SysRole.Fields.deptCheckStrictly, Map.of("1", "是", "0", "否", "true", "是", "false", "否"),
            SysRole.Fields.dataScope, Map.of(Constants.Dept.DATA_SCOPE_ALL, "全部数据权限",
                    Constants.Dept.DATA_SCOPE_CUSTOM, "自定数据权限",
                    Constants.Dept.DATA_SCOPE_DEPT, "本部门数据权限",
                    Constants.Dept.DATA_SCOPE_DEPT_AND_CHILD, "本部门及以下数据权限",
                    Constants.Dept.DATA_SCOPE_SELF, "仅本人数据权限"));

    public static final Set<String> SENSITIVE_FIELDS = Set.of(
            SysUser.Fields.email, SysUser.Fields.phonenumber, SysUser.Fields.avatar);

    /** 资料字段之外的变化一律随业务事务保存，避免权限变更漏记。 */
    public static final Set<String> PROFILE_FIELDS = Set.of(
            SysUser.Fields.nickName, SysUser.Fields.email, SysUser.Fields.phonenumber,
            SysUser.Fields.sex, SysUser.Fields.avatar, BaseEntity.Fields.remark);

    public static final Map<String, String> FIELDS = Map.ofEntries(
            Map.entry(SysUser.Fields.userName, "用户名称"), Map.entry(SysUser.Fields.nickName, "用户昵称"),
            Map.entry(SysUser.Fields.userType, "用户类型"), Map.entry(SysUser.Fields.deptId, "归属部门"),
            Map.entry(SysUser.Fields.email, "用户邮箱"), Map.entry(SysUser.Fields.phonenumber, "手机号码"),
            Map.entry(SysUser.Fields.sex, "用户性别"), Map.entry(SysUser.Fields.avatar, "头像地址"),
            Map.entry(SysUser.Fields.status, "状态"), Map.entry(BaseEntity.Fields.remark, "备注"),
            Map.entry(SysUser.Fields.roleIds, "角色"), Map.entry(SysUser.Fields.postIds, "岗位"),
            Map.entry(SysRole.Fields.roleName, "角色名称"), Map.entry(SysRole.Fields.roleKey, "权限字符"),
            Map.entry(SysRole.Fields.roleSort, "显示顺序"), Map.entry(SysRole.Fields.dataScope, "数据范围"),
            Map.entry(SysRole.Fields.menuCheckStrictly, "菜单关联"),
            Map.entry(SysRole.Fields.deptCheckStrictly, "部门关联"),
            Map.entry(SysRole.Fields.menuIds, "菜单权限"), Map.entry(SysRole.Fields.deptIds, "授权部门"));
}
