package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 账号所属的用户类型。 */
@Getter
@AllArgsConstructor
public enum UserType implements IEnums<String, String> {
    /** 系统用户（00） */
    SYSTEM("系统用户", "00");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
