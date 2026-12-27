package com.ruoyi.common.constant;

import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.dto.SysMenuEditDto;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysDictType;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.Set;

/** 变更审计的稳定标识和显示名称。历史记录保存字段标识，三端统一取这里的中文名。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ChangeLogConstants {
    /** 每页最多返回的变更记录数 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 在请求上下文中传递变更事件编号的属性名 */
    public static final String EVENT_ATTRIBUTE = ChangeLogConstants.class.getName() + ".eventId";
    /** 用户管理的来源和用户对象标识 */
    public static final String USER = "user";
    /** 角色管理的来源和角色对象标识 */
    public static final String ROLE = "role";
    /** 菜单管理的来源和菜单对象标识 */
    public static final String MENU = "menu";
    /** 部门管理的来源和部门对象标识 */
    public static final String DEPT = "dept";
    /** 岗位管理的来源和岗位对象标识 */
    public static final String POST = "post";
    /** 字典管理的来源和字典类型对象标识 */
    public static final String DICT = "dict";
    /** 字典项对象标识，归属字典管理 */
    public static final String DATA = "data";
    /** 参数设置的来源和参数对象标识 */
    public static final String CONFIG = "config";
    /** 通知公告的来源和公告对象标识 */
    public static final String NOTICE = "notice";
    /** 批量保存显示顺序的动作标识 */
    public static final String SORT = "sort";
    /** 查看部门变更记录所需的业务权限 */
    public static final String DEPT_QUERY = "system:dept:query";
    /** 识别密码、口令等敏感键名的正则表达式，忽略大小写 */
    public static final String PASSWORD_KEY_PATTERN = "(?i)(password|passwd|passphrase|pwd|口令|密码)";
    /** 代替敏感字段原值的固定掩码 */
    public static final String MASK = "******";
    /** 部门邮箱在变更明细中的显示名称 */
    public static final String DEPT_EMAIL_LABEL = "邮箱";
    /** 公告状态码与显示名称的对应关系 */
    public static final Map<String, String> NOTICE_STATUS = Map.of("0", "正常", "1", "关闭");
    /** 新增记录的动作标识 */
    public static final String CREATE = "create";
    /** 修改记录的动作标识 */
    public static final String UPDATE = "update";
    /** 删除记录的动作标识 */
    public static final String DELETE = "delete";
    /** 启用或停用记录的动作标识 */
    public static final String CHANGE_STATUS = "status";
    /** 重置密码的动作标识，仅记录操作，不保存密码 */
    public static final String RESET_PASSWORD = "resetPassword";
    /** 分配权限的动作标识 */
    public static final String GRANT = "grant";
    /** 撤销授权的动作标识 */
    public static final String REVOKE = "revoke";
    /** 调整角色数据范围的动作标识 */
    public static final String SCOPE = "scope";
    /** 批量导入的动作标识 */
    public static final String IMPORT = "import";
    /** 查看用户变更记录所需的业务权限 */
    public static final String USER_QUERY = "system:user:query";
    /** 查看角色变更记录所需的业务权限 */
    public static final String ROLE_QUERY = "system:role:query";
    /** 查看已删除对象的完整变更明细所需的权限 */
    public static final String DELETED_DETAIL = "monitor:changelog:deleted";

    /** 业务对象类型与显示名称的映射 */
    public static final Map<String, String> OBJECTS = Map.ofEntries(
            Map.entry(USER, "用户"),
            Map.entry(ROLE, "角色"),
            Map.entry(MENU, "菜单"),
            Map.entry(DEPT, "部门"),
            Map.entry(POST, "岗位"),
            Map.entry(DICT, "字典类型"),
            Map.entry(DATA, "字典数据"),
            Map.entry(CONFIG, "参数"),
            Map.entry(NOTICE, "公告"));
    /** 发起功能标识与显示名称的映射 */
    public static final Map<String, String> SOURCES = Map.ofEntries(
            Map.entry(USER, "用户管理"),
            Map.entry(ROLE, "角色管理"),
            Map.entry(MENU, "菜单管理"),
            Map.entry(DEPT, "部门管理"),
            Map.entry(POST, "岗位管理"),
            Map.entry(DICT, "字典管理"),
            Map.entry(CONFIG, "参数设置"),
            Map.entry(NOTICE, "通知公告"));
    /** 各对象类型对应的业务查询权限 */
    public static final Map<String, String> QUERY_PERMISSIONS = Map.ofEntries(
            Map.entry(USER, USER_QUERY),
            Map.entry(ROLE, ROLE_QUERY),
            Map.entry(MENU, "system:menu:query"),
            Map.entry(DEPT, DEPT_QUERY),
            Map.entry(POST, "system:post:query"),
            Map.entry(DICT, "system:dict:query"),
            Map.entry(DATA, "system:dict:query"),
            Map.entry(CONFIG, "system:config:query"),
            Map.entry(NOTICE, "system:notice:query"));
    /** 变更动作标识与显示名称的映射 */
    public static final Map<String, String> ACTIONS = Map.ofEntries(
            Map.entry(CREATE, "新增"), Map.entry(UPDATE, "修改"), Map.entry(DELETE, "删除"),
            Map.entry(CHANGE_STATUS, "状态修改"), Map.entry(RESET_PASSWORD, "重置密码"),
            Map.entry(GRANT, "授权"), Map.entry(REVOKE, "取消授权"), Map.entry(SCOPE, "数据权限"),
            Map.entry(IMPORT, "导入"), Map.entry(SORT, "保存排序"));

    /** 业务代码与当时的中文含义一同保留，调用方始终能读取原始代码。 */
    public static final Map<String, Map<String, String>> VALUE_LABELS = Map.ofEntries(
            Map.entry(SysMenu.Fields.menuType, Map.of("M", "目录", "C", "菜单", "F", "按钮")),
            Map.entry(SysMenu.Fields.visible, Map.of("0", "显示", "1", "隐藏")),
            Map.entry(SysMenu.Fields.isFrame, Map.of("0", "是", "1", "否")),
            Map.entry(SysMenu.Fields.isCache, Map.of("0", "缓存", "1", "不缓存")),
            Map.entry(SysUser.Fields.userType, Map.of("00", "系统用户")),
            Map.entry(SysUser.Fields.sex, Map.of("0", "男", "1", "女", "2", "未知")),
            Map.entry(SysUser.Fields.status, Map.of(UserConstants.NORMAL, "正常", UserConstants.USER_DISABLE, "停用")),
            Map.entry(SysRole.Fields.menuCheckStrictly, Map.of("1", "是", "0", "否", "true", "是", "false", "否")),
            Map.entry(SysRole.Fields.deptCheckStrictly, Map.of("1", "是", "0", "否", "true", "是", "false", "否")),
            Map.entry(SysDictData.Fields.isDefault, Map.of("Y", "是", "N", "否")),
            Map.entry(SysConfig.Fields.configType, Map.of("Y", "是", "N", "否")),
            Map.entry(SysNotice.Fields.noticeType, Map.of("1", "通知", "2", "公告")),
            Map.entry(SysRole.Fields.dataScope, Map.of(Constants.Dept.DATA_SCOPE_ALL, "全部数据权限",
                    Constants.Dept.DATA_SCOPE_CUSTOM, "自定数据权限",
                    Constants.Dept.DATA_SCOPE_DEPT, "本部门数据权限",
                    Constants.Dept.DATA_SCOPE_DEPT_AND_CHILD, "本部门及以下数据权限",
                    Constants.Dept.DATA_SCOPE_SELF, "仅本人数据权限")));

    /**
     * 将已登记字段的代码转换为审计和导出共用的显示文本。
     *
     * @param field 已配置值映射的字段名
     * @param value 业务字段的原始值
     * @return 显示文本，空值保持为空，未知代码保留原值
     */
    public static String label(String field, String value) {
        return value == null ? null : VALUE_LABELS.get(field).getOrDefault(value, value);
    }

    /** 对普通账号隐藏前后值的敏感字段集合 */
    public static final Set<String> SENSITIVE_FIELDS = Set.of(
            SysUser.Fields.email, SysUser.Fields.phonenumber, SysUser.Fields.avatar,
            SysDept.Fields.phone, SysConfig.Fields.configValue);

    /** 资料字段之外的变化一律随业务事务保存，避免权限变更漏记。 */
    public static final Set<String> PROFILE_FIELDS = Set.of(
            SysUser.Fields.nickName, SysUser.Fields.email, SysUser.Fields.phonenumber,
            SysUser.Fields.sex, SysUser.Fields.avatar, BaseEntity.Fields.remark);

    /** 可展示的审计字段标识与中文名称的映射 */
    public static final Map<String, String> FIELDS = Map.<String, String>ofEntries(
            Map.entry(SysUser.Fields.userName, "用户名称"), Map.entry(SysUser.Fields.nickName, "用户昵称"),
            Map.entry(SysUser.Fields.userType, "用户类型"), Map.entry(SysUser.Fields.sysDeptId, "归属部门"),
            Map.entry(SysUser.Fields.email, "用户邮箱"), Map.entry(SysUser.Fields.phonenumber, "手机号码"),
            Map.entry(SysUser.Fields.sex, "用户性别"), Map.entry(SysUser.Fields.avatar, "头像地址"),
            Map.entry(SysUser.Fields.status, "状态"), Map.entry(BaseEntity.Fields.remark, "备注"),
            Map.entry(SysUser.Fields.roleIds, "角色"), Map.entry(SysUser.Fields.postIds, "岗位"),
            Map.entry(SysRole.Fields.roleName, "角色名称"), Map.entry(SysRole.Fields.roleKey, "权限字符"),
            Map.entry(SysRole.Fields.roleSort, "显示顺序"), Map.entry(SysRole.Fields.dataScope, "数据范围"),
            Map.entry(SysRole.Fields.menuCheckStrictly, "菜单关联"),
            Map.entry(SysRole.Fields.deptCheckStrictly, "部门关联"),
            Map.entry(SysRole.Fields.menuIds, "菜单权限"), Map.entry(SysRole.Fields.deptIds, "授权部门"),
            Map.entry(SysMenu.Fields.menuName, "菜单名称"),
            Map.entry(SysMenuEditDto.Fields.parentId, "上级编号"),
            Map.entry(SysMenu.Fields.orderNum, "显示排序"),
            Map.entry(SysMenu.Fields.path, "路由地址"),
            Map.entry(SysMenu.Fields.component, "组件路径"),
            Map.entry(SysMenu.Fields.query, "路由参数"),
            Map.entry(SysMenu.Fields.routeName, "路由名称"),
            Map.entry(SysMenu.Fields.isFrame, "是否外链"),
            Map.entry(SysMenu.Fields.isCache, "是否缓存"),
            Map.entry(SysMenu.Fields.menuType, "菜单类型"),
            Map.entry(SysMenu.Fields.visible, "显示状态"),
            Map.entry(SysMenu.Fields.perms, "权限标识"),
            Map.entry(SysMenu.Fields.icon, "菜单图标"),
            Map.entry(SysDept.Fields.deptName, "部门名称"),
            Map.entry(SysDept.Fields.ancestors, "祖级列表"),
            Map.entry(SysDept.Fields.leader, "负责人"),
            Map.entry(SysDept.Fields.phone, "联系电话"),
            Map.entry(SysDictType.Fields.dictName, "字典名称"),
            Map.entry(SysDictType.Fields.dictType, "字典类型"),
            Map.entry(SysDictData.Fields.dictSort, "字典排序"),
            Map.entry(SysDictData.Fields.dictLabel, "字典标签"),
            Map.entry(SysDictData.Fields.dictValue, "字典键值"),
            Map.entry(SysDictData.Fields.cssClass, "样式属性"),
            Map.entry(SysDictData.Fields.listClass, "回显样式"),
            Map.entry(SysDictData.Fields.isDefault, "是否默认"),
            Map.entry(SysPost.Fields.postCode, "岗位编码"),
            Map.entry(SysPost.Fields.postName, "岗位名称"),
            Map.entry(SysPost.Fields.postSort, "岗位排序"),
            Map.entry(SysConfig.Fields.configName, "参数名称"),
            Map.entry(SysConfig.Fields.configKey, "参数键名"),
            Map.entry(SysConfig.Fields.configValue, "参数键值"),
            Map.entry(SysConfig.Fields.configType, "系统内置"),
            Map.entry(SysNotice.Fields.noticeTitle, "公告标题"),
            Map.entry(SysNotice.Fields.noticeType, "公告类型"),
            Map.entry(SysNotice.Fields.noticeContent, "公告内容"));
}
