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
import com.ruoyi.common.enums.BinaryFlag;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.DataScopeType;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.MenuCache;
import com.ruoyi.common.enums.MenuFrame;
import com.ruoyi.common.enums.MenuType;
import com.ruoyi.common.enums.MenuVisibility;
import com.ruoyi.common.enums.NoticeStatus;
import com.ruoyi.common.enums.NoticeType;
import com.ruoyi.common.enums.UserSex;
import com.ruoyi.common.enums.UserType;
import com.ruoyi.common.enums.YesNo;
import com.ruoyi.common.interf.IEnums;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** 变更审计的稳定标识和显示名称。历史记录保存字段标识，三端统一取这里的中文名。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ChangeLogConstants {
    /** 每页最多返回的变更记录数 */
    public static final int MAX_PAGE_SIZE = 100;

    /** 在请求上下文中传递变更事件编号的属性名 */
    public static final String EVENT_ATTRIBUTE = ChangeLogConstants.class.getName() + ".eventId";
    /** 查看部门变更记录所需的业务权限 */
    public static final String DEPT_QUERY = "system:dept:query";
    /** 识别密码、口令等敏感键名的正则表达式，忽略大小写 */
    public static final String PASSWORD_KEY_PATTERN = "(?i)(password|passwd|passphrase|pwd|口令|密码)";
    /** 代替敏感字段原值的固定掩码 */
    public static final String MASK = "******";
    /** 部门邮箱在变更明细中的显示名称 */
    public static final String DEPT_EMAIL_LABEL = "邮箱";
    /** 公告状态码与显示名称的对应关系 */
    public static final Map<String, String> NOTICE_STATUS = labels(NoticeStatus.values());
    /** 查看用户变更记录所需的业务权限 */
    public static final String USER_QUERY = "system:user:query";
    /** 查看角色变更记录所需的业务权限 */
    public static final String ROLE_QUERY = "system:role:query";
    /** 查看已删除对象的完整变更明细所需的权限 */
    public static final String DELETED_DETAIL = "monitor:changelog:deleted";

    /** 业务对象类型与显示名称的映射 */
    public static final Map<String, String> OBJECTS = labels(ChangeObjectType.values());
    /** 发起功能标识与显示名称的映射 */
    public static final Map<String, String> SOURCES = labels(ChangeSource.values());
    /** 各对象类型对应的业务查询权限 */
    public static final Map<String, String> QUERY_PERMISSIONS = Map.ofEntries(
            Map.entry(ChangeObjectType.USER.getValue(), USER_QUERY),
            Map.entry(ChangeObjectType.ROLE.getValue(), ROLE_QUERY),
            Map.entry(ChangeObjectType.MENU.getValue(), "system:menu:query"),
            Map.entry(ChangeObjectType.DEPT.getValue(), DEPT_QUERY),
            Map.entry(ChangeObjectType.POST.getValue(), "system:post:query"),
            Map.entry(ChangeObjectType.DICT.getValue(), "system:dict:query"),
            Map.entry(ChangeObjectType.DATA.getValue(), "system:dict:query"),
            Map.entry(ChangeObjectType.CONFIG.getValue(), "system:config:query"),
            Map.entry(ChangeObjectType.NOTICE.getValue(), "system:notice:query"));
    /** 变更动作标识与显示名称的映射 */
    public static final Map<String, String> ACTIONS = labels(ChangeAction.values());

    /** 关联选择字段同时接受数据库标志和布尔文本。 */
    private static final Map<String, String> CHECK_LABELS = Map.of(
            BinaryFlag.YES.getValue(), BinaryFlag.YES.getLabel(), Boolean.TRUE.toString(), BinaryFlag.YES.getLabel(),
            BinaryFlag.NO.getValue(), BinaryFlag.NO.getLabel(), Boolean.FALSE.toString(), BinaryFlag.NO.getLabel());

    /** 业务代码与当时的中文含义一同保留，调用方始终能读取原始代码。 */
    public static final Map<String, Map<String, String>> VALUE_LABELS = Map.ofEntries(
            Map.entry(SysMenu.Fields.menuType, labels(MenuType.values())),
            Map.entry(SysMenu.Fields.visible, labels(MenuVisibility.values())),
            Map.entry(SysMenu.Fields.isFrame, labels(MenuFrame.values())),
            Map.entry(SysMenu.Fields.isCache, labels(MenuCache.values())),
            Map.entry(SysUser.Fields.userType, labels(UserType.values())),
            Map.entry(SysUser.Fields.sex, labels(UserSex.values())),
            Map.entry(SysUser.Fields.status, labels(EnableStatus.values())),
            Map.entry(SysRole.Fields.menuCheckStrictly, CHECK_LABELS),
            Map.entry(SysRole.Fields.deptCheckStrictly, CHECK_LABELS),
            Map.entry(SysDictData.Fields.isDefault, labels(YesNo.values())),
            Map.entry(SysConfig.Fields.configType, labels(YesNo.values())),
            Map.entry(SysNotice.Fields.noticeType, labels(NoticeType.values())),
            Map.entry(SysRole.Fields.dataScope, labels(DataScopeType.values())));

    /**
     * 根据枚举生成只读索引，审计和导出使用同一份编码与显示名称。
     *
     * @param options 可选的枚举项
     * @return 按业务编码索引的显示名称
     */
    private static Map<String, String> labels(IEnums<String, String>[] options) {
        Map<String, String> result = new HashMap<String, String>();
        for (IEnums<String, String> option : options) {
            result.put(option.getValue(), option.getLabel());
        }
        return Map.copyOf(result);
    }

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
