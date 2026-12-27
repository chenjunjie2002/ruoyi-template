package com.ruoyi.common.constant;

import io.jsonwebtoken.Claims;

import java.util.Locale;

/**
 * 通用常量信息
 *
 * @author ruoyi
 */
public class Constants {
    /** 逻辑删除字段的有效记录标记 */
    public static final String NOT_DELETED = "0";
    /** 逻辑删除字段的已删除标记 */
    public static final String DELETED = "1";

    /** 个人头像在存储空间中的对象键前缀 */
    public static final String FILE_AVATAR_PREFIX = "avatar/";
    /** 公告图片和通用附件的对象键前缀 */
    public static final String FILE_UPLOAD_PREFIX = "upload/";
    /** 头像对象键校验规则，限定用户目录和 PNG 文件名 */
    public static final String FILE_AVATAR_KEY_PATTERN = FILE_AVATAR_PREFIX + "[0-9]+/[a-f0-9]{32}[.]png";
    /** 上传文件名允许的最大字符数 */
    public static final int FILE_NAME_MAX_LENGTH = 255;
    /** 头像对象键允许的最大字符数 */
    public static final int FILE_AVATAR_KEY_MAX_LENGTH = 128;
    /** 上传签名策略有效期（秒） */
    public static final int FILE_POLICY_SECONDS = 300;
    /** 允许上传的原始文件大小上限（字节） */
    public static final int FILE_MAX_BYTES = 10 * 1024 * 1024;

    /**
     * UTF-8 字符集
     */
    public static final String UTF8 = "UTF-8";

    /**
     * GBK 字符集
     */
    public static final String GBK = "GBK";

    /**
     * 系统语言
     */
    public static final Locale DEFAULT_LOCALE = Locale.SIMPLIFIED_CHINESE;

    /**
     * www主域
     */
    public static final String WWW = "www.";

    /**
     * http请求
     */
    public static final String HTTP = "http://";

    /**
     * https请求
     */
    public static final String HTTPS = "https://";

    /**
     * 通用成功标识
     */
    public static final String SUCCESS = "0";

    /**
     * 通用失败标识
     */
    public static final String FAIL = "1";

    /**
     * 登录成功
     */
    public static final String LOGIN_SUCCESS = "Success";

    /**
     * 注销
     */
    public static final String LOGOUT = "Logout";

    /**
     * 注册
     */
    public static final String REGISTER = "Register";

    /**
     * 登录失败
     */
    public static final String LOGIN_FAIL = "Error";

    /**
     * 所有权限标识
     */
    public static final String ALL_PERMISSION = "*:*:*";

    /**
     * 管理员角色权限标识
     */
    public static final String SUPER_ADMIN = "admin";

    /**
     * 角色权限分隔符
     */
    public static final String ROLE_DELIMITER = ",";

    /**
     * 权限标识分隔符
     */
    public static final String PERMISSION_DELIMITER = ",";

    /**
     * 验证码有效期（分钟）
     */
    public static final Integer CAPTCHA_EXPIRATION = 2;

    /**
     * 令牌
     */
    public static final String TOKEN = "token";

    /** Authorization 请求头中令牌前的 Bearer 标识及空格 */
    public static final String TOKEN_PREFIX = "Bearer ";

    /** JWT 中存放登录会话标识的声明名称 */
    public static final String LOGIN_USER_KEY = "login_user_key";

    /**
     * 用户ID
     */
    public static final String JWT_USERID = "userid";

    /**
     * 用户名称
     */
    public static final String JWT_USERNAME = Claims.SUBJECT;

    /**
     * 用户头像
     */
    public static final String JWT_AVATAR = "avatar";

    /**
     * 创建时间
     */
    public static final String JWT_CREATED = "created";

    /**
     * 用户权限
     */
    public static final String JWT_AUTHORITIES = "authorities";

    /** 对外访问本地公开资源的路径前缀 */
    public static final String RESOURCE_PREFIX = "/profile";

    /**
     * RMI 远程方法调用
     */
    public static final String LOOKUP_RMI = "rmi:";

    /**
     * LDAP 远程方法调用
     */
    public static final String LOOKUP_LDAP = "ldap:";

    /**
     * LDAPS 远程方法调用
     */
    public static final String LOOKUP_LDAPS = "ldaps:";

    /**
     * 自动识别json对象白名单配置（仅允许解析的包名，范围越小越安全）
     */
    public static final String[] JSON_WHITELIST_STR = {"com.ruoyi"};

    /**
     * 部门相关常量
     */
    public static class Dept {
        /**
         * 全部数据权限
         */
        public static final String DATA_SCOPE_ALL = "1";

        /**
         * 自定数据权限
         */
        public static final String DATA_SCOPE_CUSTOM = "2";

        /**
         * 部门数据权限
         */
        public static final String DATA_SCOPE_DEPT = "3";

        /**
         * 部门及以下数据权限
         */
        public static final String DATA_SCOPE_DEPT_AND_CHILD = "4";

        /**
         * 仅本人数据权限
         */
        public static final String DATA_SCOPE_SELF = "5";
    }

    /** 算术验证码。 */
    public static final String CAPTCHA_MATH = "math";
}
