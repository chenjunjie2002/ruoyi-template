package com.ruoyi.common.annotation;

import com.ruoyi.common.interf.IEnums;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.io.Serializable;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 按枚举的业务编码校验原始字段，保留接口的字符串或整数类型。 */
@Documented
@Constraint(validatedBy = EnumCode.Validator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface EnumCode {
    /**
     * 指定提供可选业务编码的枚举。
     *
     * @return 枚举类型
     */
    Class<? extends IEnums<?, ?>> value();

    /**
     * 指定编码不匹配时的提示。
     *
     * @return 校验失败消息
     */
    String message() default "选项值无效";

    /**
     * 指定校验分组。
     *
     * @return 生效的分组
     */
    Class<?>[] groups() default {};

    /**
     * 指定约束的附加信息。
     *
     * @return 校验载荷类型
     */
    Class<? extends Payload>[] payload() default {};

    /** 使用枚举编码的原始类型比较，必填要求由字段上的非空约束处理。 */
    class Validator implements ConstraintValidator<EnumCode, Serializable> {
        /** 当前字段可选的枚举项。 */
        private IEnums<?, ?>[] options;

        /**
         * 读取当前字段指定的枚举项。
         *
         * @param constraint 字段上的枚举编码约束
         * @throws IllegalArgumentException 指定的类型不是枚举
         */
        @Override
        public void initialize(EnumCode constraint) {
            options = constraint.value().getEnumConstants();
            if (options == null) {
                throw new IllegalArgumentException("编码校验需要枚举类型");
            }
        }

        /**
         * 核对提交的值是否为枚举声明的编码。
         *
         * @param value 字段原始值
         * @param context 校验上下文
         * @return 未提供值或编码匹配时为 true
         */
        @Override
        public boolean isValid(Serializable value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            for (IEnums<?, ?> option : options) {
                if (value.equals(option.getValue())) {
                    return true;
                }
            }
            return false;
        }
    }
}
