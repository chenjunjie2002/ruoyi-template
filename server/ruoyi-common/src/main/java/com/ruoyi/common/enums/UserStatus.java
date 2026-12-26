package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态。
 */
@Getter
@AllArgsConstructor
public enum UserStatus implements IEnums<String, String> {
    OK("正常", "0"),
    DISABLE("停用", "1");

    private final String label;
    private final String value;
}
