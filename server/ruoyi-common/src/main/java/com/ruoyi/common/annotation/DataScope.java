package com.ruoyi.common.annotation;

import java.lang.annotation.*;

/**
 * 数据权限过滤注解
 *
 * @author ruoyi
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {
    /**
     * 指定用于匹配用户角色的查询权限。
     *
     * @return 逗号分隔的权限标识，留空时使用当前鉴权上下文
     */
    public String permission() default "";
}
