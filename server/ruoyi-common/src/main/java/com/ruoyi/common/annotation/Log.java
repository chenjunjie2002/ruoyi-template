package com.ruoyi.common.annotation;

import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.OperatorType;
import java.lang.annotation.*;

/** 仅适用于 MVC 接口方法和 Feign 接口方法。 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {
    /**
     * 指定日志标题，Feign 方法可用 {year} 等占位符引用非敏感路径参数。
     *
     * @return 操作标题模板
     */
    String title() default "";

    /**
     * 指定本次调用对应的业务动作。
     *
     * @return 操作类型，默认为其他
     * @see com.ruoyi.common.enums.BusinessType
     */
    BusinessType businessType() default BusinessType.OTHER;

    /**
     * 指定触发操作的主体类别。
     *
     * @return 操作人类型，默认为后台用户
     * @see com.ruoyi.common.enums.OperatorType
     */
    OperatorType operatorType() default OperatorType.MANAGE;

    /**
     * 控制本条日志是否允许清除，子调用独立配置。
     *
     * @return 允许清除时为 true
     */
    boolean clearable() default true;
}
