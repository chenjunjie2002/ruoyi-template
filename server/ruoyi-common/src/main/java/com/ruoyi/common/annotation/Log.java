package com.ruoyi.common.annotation;

import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.OperatorType;

import java.lang.annotation.*;

/**
 * 仅适用于 MVC 接口方法和 Feign 接口方法。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {
    /**
     * Feign 标题可显式引用非敏感路径变量，例如“获取{year}年节假日”。
     */
    String title() default "";

    BusinessType businessType() default BusinessType.OTHER;

    OperatorType operatorType() default OperatorType.MANAGE;

    /**
     * 清除权限只作用于当前节点，子调用单独声明。
     */
    boolean clearable() default true;
}
