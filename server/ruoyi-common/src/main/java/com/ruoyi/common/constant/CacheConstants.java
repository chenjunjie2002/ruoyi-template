package com.ruoyi.common.constant;

/**
 * Redis 业务缓存的键名和分组前缀。
 *
 * @author ruoyi
 */
public class CacheConstants {
    /** 按会话标识缓存登录主体的键前缀 */
    public static final String LOGIN_TOKEN_KEY = "login_tokens:";

    /** 角色、菜单或账号授权最后一次提交对应的版本。 */
    public static final String AUTHORIZATION_VERSION = "authorization_version";

    /** 按验证码 uuid 缓存正确答案的键前缀 */
    public static final String CAPTCHA_CODE_KEY = "captcha_codes:";

    /** 系统参数缓存键前缀，后接参数键名 */
    public static final String SYS_CONFIG_KEY = "sys_config:";

    /** 字典选项缓存键前缀，后接类型标识 */
    public static final String SYS_DICT_KEY = "sys_dict:";

    /** 重复提交检测记录的缓存键前缀 */
    public static final String REPEAT_SUBMIT_KEY = "repeat_submit:";

    /** 请求限流计数器的缓存键前缀 */
    public static final String RATE_LIMIT_KEY = "rate_limit:";

    /** 登录密码错误计数的缓存键前缀，后接账号 */
    public static final String PWD_ERR_CNT_KEY = "pwd_err_cnt:";
}
