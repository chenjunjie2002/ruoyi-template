package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 用户性别，对应字典 sys_user_sex。 */
@Getter
@AllArgsConstructor
public enum UserSex implements IEnums<String, String> {
    /** 男（0） */
    MALE("男", "0"),
    /** 女（1） */
    FEMALE("女", "1"),
    /** 未知（2） */
    UNKNOWN("未知", "2");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
