package com.ruoyi.common.xss;

import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.html.EscapeUtil;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * 自定义xss校验注解实现
 *
 * @author ruoyi
 */
public class XssValidator implements ConstraintValidator<Xss, String> {
    /**
     * 校验非空文本是否能原样通过 HTML 内容清理。
     *
     * @param value 待校验的字符串
     * @param constraintValidatorContext 约束校验上下文
     * @return 文本为空白或清理前后相同时为 true
     */
    @Override
    public boolean isValid(String value, ConstraintValidatorContext constraintValidatorContext) {
        if (StringUtils.isBlank(value)) {
            return true;
        }
        return !containsHtml(value);
    }

    /**
     * 比较文本清理前后的内容。
     *
     * @param value 待检查的字符串
     * @return 过滤器改写了文本时为 true
     */
    public static boolean containsHtml(String value) {
        // 如果清洗后和原文不一致，说明包含危险内容
        String cleaned = EscapeUtil.clean(value);
        return !cleaned.equals(value);
    }
}