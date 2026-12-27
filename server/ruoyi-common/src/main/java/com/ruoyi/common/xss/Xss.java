package com.ruoyi.common.xss;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义xss校验注解
 *
 * @author ruoyi
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(value = {ElementType.METHOD, ElementType.FIELD, ElementType.CONSTRUCTOR, ElementType.PARAMETER})
@Constraint(validatedBy = {XssValidator.class})
public @interface Xss {
    /**
     * 指定文本含禁用标签时的校验消息。
     *
     * @return 校验失败提示
     */
    String message()

            default "不允许任何脚本运行";

    /**
     * 限制该约束生效的校验分组。
     *
     * @return 参与校验的分组类型
     */
    Class<?>[] groups() default {};

    /**
     * 为约束附加供校验框架读取的元数据。
     *
     * @return 约束负载类型
     */
    Class<? extends Payload>[] payload() default {};
}
