package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** PC 端按系统参数 sys.account.chrtype 检查的新密码字符要求。 */
@Getter
@AllArgsConstructor
public enum PasswordRule implements IEnums<String, String> {
    /** 排除非法字符（0） */
    DEFAULT("排除非法字符", "0"),
    /** 仅数字（1） */
    DIGITS("仅数字", "1"),
    /** 仅英文字母（2） */
    LETTERS("仅英文字母", "2"),
    /** 同时包含英文字母和数字且不含其他字符（3） */
    ALPHANUMERIC("同时包含英文字母和数字且不含其他字符", "3"),
    /** 同时包含英文字母、数字和特殊字符（4） */
    COMPLEX("同时包含英文字母、数字和特殊字符", "4");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 系统参数的配置值 */
    private final String value;
}
