package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 用户状态。 */
@Getter
@AllArgsConstructor
public enum UserStatus implements IEnums<String, String> {
    /** 正常（0） */
    OK("正常", "0"),
    /** 停用（1） */
    DISABLE("停用", "1");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
