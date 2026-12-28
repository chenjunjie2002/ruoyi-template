package com.ruoyi.common.constant;

/**
 * 用户常量信息
 *
 * @author ruoyi
 */
public class UserConstants {
    /**
     * 无登录用户时的审计账号
     */
    public static final String SYSTEM_OPERATOR = "system";

    /**
     * 平台内系统用户的唯一标志
     */
    public static final String SYS_USER = "SYS_USER";

    /** 用户昵称允许的最大字符数 */
    public static final int NICK_NAME_MAX_LENGTH = 30;
    /** 用户邮箱允许的最大字符数 */
    public static final int EMAIL_MAX_LENGTH = 50;
    /** 个人资料中的十一位手机号码校验规则 */
    public static final String MOBILE_PATTERN = "1[3-9][0-9]{9}";
    /**
     * SysUserMapper.updateUser 使用此值跳过部门字段。
     */
    public static final String KEEP_DEPT_ID = "0";

    /** 顶级菜单使用的虚拟父节点编号 */
    public static final String MENU_ROOT_ID = "0";
    /** 菜单未选择图标时的占位值 */
    public static final String MENU_DEFAULT_ICON = "#";
    /** 面包屑中不可点击的路由标记 */
    public static final String NO_REDIRECT = "noRedirect";

    /** 内置管理员的用户编号 */
    public static final String ADMIN_USER_ID = "1";
    /** 内置管理员的角色编号 */
    public static final String ADMIN_ROLE_ID = "1";

    /** 未启用的表单构建组件路径前缀 */
    public static final String FORM_BUILDER_COMPONENT = "tool/build/";
    /** 系统工具目录的路由路径 */
    public static final String TOOL_DIRECTORY = "tool";

    /**
     * Layout组件标识
     */
    public final static String LAYOUT = "Layout";

    /**
     * ParentView组件标识
     */
    public final static String PARENT_VIEW = "ParentView";

    /**
     * InnerLink组件标识
     */
    public final static String INNER_LINK = "InnerLink";

    /**
     * 校验是否唯一的返回标识
     */
    public final static boolean UNIQUE = true;
    /** 唯一性校验发现重复记录的返回值 */
    public final static boolean NOT_UNIQUE = false;

    /** 登录和注册允许的最短账号长度 */
    public static final int USERNAME_MIN_LENGTH = 2;
    /** 登录和注册允许的最长账号长度 */
    public static final int USERNAME_MAX_LENGTH = 20;

    /** 登录和注册允许的最短密码长度 */
    public static final int PASSWORD_MIN_LENGTH = 5;
    /** 登录和注册允许的最长密码长度 */
    public static final int PASSWORD_MAX_LENGTH = 20;

    /** 导航栏展示的最新公告数。 */
    public static final int NOTICE_TOP_LIMIT = 5;

    /** 控制初始密码修改提醒的系统参数键名 */
    public static final String INIT_PASSWORD_MODIFY = "sys.account.initPasswordModify";
    /** 导入新用户时读取初始密码的系统参数键名 */
    public static final String INIT_PASSWORD = "sys.user.initPassword";
    /** 用户导入每批预取账号和部门信息的行数 */
    public static final int IMPORT_BATCH_SIZE = 500;
    /** 启用初始密码修改提醒的参数值 */
    public static final int INIT_PASSWORD_MODIFY_ENABLED = 1;
    /** 设置密码有效天数的系统参数键名 */
    public static final String PASSWORD_VALIDATE_DAYS = "sys.account.passwordValidateDays";
    /** 设置密码字符类型规则的系统参数键名 */
    public static final String ACCOUNT_CHRTYPE = "sys.account.chrtype";
    /** 控制是否允许账号注册的系统参数键名 */
    public static final String ACCOUNT_REGISTER = "sys.account.registerUser";
}
