package com.ruoyi.common.annotation;

import java.lang.annotation.*;

/**
 * 自定义注解防止表单重复提交
 *
 * @author ruoyi
 *
 */
@Inherited
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RepeatSubmit {
    /**
     * 指定相同请求视为重复提交的最短间隔。
     *
     * @return 允许再次提交前需等待的毫秒数
     */
    public int interval() default 5000;

    /**
     * 指定拒绝重复提交时返回的提示。
     *
     * @return 用户可见的提示文本
     */
    public String message() default "不允许重复提交，请稍候再试";
}
