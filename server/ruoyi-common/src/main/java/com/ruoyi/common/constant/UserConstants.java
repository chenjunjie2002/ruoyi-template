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

    /**
     * 正常状态
     */
    public static final String NORMAL = "0";

    /**
     * 异常状态
     */
    public static final String EXCEPTION = "1";

    /**
     * 用户封禁状态
     */
    public static final String USER_DISABLE = "1";

    /**
     * 角色正常状态
     */
    public static final String ROLE_NORMAL = "0";

    /**
     * 角色封禁状态
     */
    public static final String ROLE_DISABLE = "1";

    /**
     * 部门正常状态
     */
    public static final String DEPT_NORMAL = "0";

    /**
     * 部门停用状态
     */
    public static final String DEPT_DISABLE = "1";

    public static final int NICK_NAME_MAX_LENGTH = 30;
    public static final int EMAIL_MAX_LENGTH = 50;
    public static final String MOBILE_PATTERN = "1[3-9][0-9]{9}";
    public static final String SEX_PATTERN = "[012]";

    /**
     * SysUserMapper.updateUser 使用此值跳过部门字段。
     */
    public static final String KEEP_DEPT_ID = "0";

    public static final String MENU_ROOT_ID = "0";
    public static final String CACHE_ENABLED = "0";
    public static final String NO_CACHE = "1";
    public static final String MENU_VISIBLE = "0";
    public static final String MENU_DEFAULT_ICON = "#";
    public static final String MENU_HIDDEN = "1";
    public static final String NO_REDIRECT = "noRedirect";

    public static final String ADMIN_USER_ID = "1";
    public static final String ADMIN_ROLE_ID = "1";

    /**
     * 字典正常状态
     */
    public static final String DICT_NORMAL = "0";

    /**
     * 是否为系统默认（是）
     */
    public static final String YES = "Y";

    /**
     * 是否菜单外链（是）
     */
    public static final String YES_FRAME = "0";

    /**
     * 是否菜单外链（否）
     */
    public static final String NO_FRAME = "1";

    /**
     * 菜单类型（目录）
     */
    public static final String TYPE_DIR = "M";

    /**
     * 菜单类型（菜单）
     */
    public static final String TYPE_MENU = "C";

    /**
     * 菜单类型（按钮）
     */
    public static final String TYPE_BUTTON = "F";

    /** 后台未启用的表单构建组件和系统工具目录。 */
    public static final String FORM_BUILDER_COMPONENT = "tool/build/";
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
    public final static boolean NOT_UNIQUE = false;

    /**
     * 用户名长度限制
     */
    public static final int USERNAME_MIN_LENGTH = 2;
    public static final int USERNAME_MAX_LENGTH = 20;

    /**
     * 密码长度限制
     */
    public static final int PASSWORD_MIN_LENGTH = 5;
    public static final int PASSWORD_MAX_LENGTH = 20;

    /** 导航栏展示的最新公告数。 */
    public static final int NOTICE_TOP_LIMIT = 5;

    /** 账号和口令相关系统参数。 */
    public static final String INIT_PASSWORD_MODIFY = "sys.account.initPasswordModify";
    public static final String INIT_PASSWORD = "sys.user.initPassword";
    public static final int IMPORT_BATCH_SIZE = 500;
    public static final int INIT_PASSWORD_MODIFY_ENABLED = 1;
    public static final String PASSWORD_VALIDATE_DAYS = "sys.account.passwordValidateDays";
    public static final String ACCOUNT_CHRTYPE = "sys.account.chrtype";
    public static final String ACCOUNT_REGISTER = "sys.account.registerUser";
}
