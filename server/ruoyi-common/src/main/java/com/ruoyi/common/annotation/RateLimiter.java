package com.ruoyi.common.annotation;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.enums.LimitType;

import java.lang.annotation.*;

/**
 * 限流注解
 *
 * @author ruoyi
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimiter {
    /**
     * 指定限流计数器的键前缀。
     *
     * @return Redis 键前缀
     */
    public String key() default CacheConstants.RATE_LIMIT_KEY;

    /**
     * 指定限流计数窗口。
     *
     * @return 窗口长度，单位为秒
     */
    public int time() default 60;

    /**
     * 限制一个计数窗口内允许的请求次数。
     *
     * @return 最大请求次数
     */
    public int count() default 100;

    /**
     * 指定是否按来源 IP 分开计数。
     *
     * @return 限流维度
     * @see com.ruoyi.common.enums.LimitType
     */
    public LimitType limitType() default LimitType.DEFAULT;
}
