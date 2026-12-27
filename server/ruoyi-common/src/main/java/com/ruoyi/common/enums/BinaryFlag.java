package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 以数字字符串表示的开关，用于筛选是否已设置密码、是否联动父子节点等条件。 */
@Getter
@AllArgsConstructor
public enum BinaryFlag implements IEnums<String, String> {
    /** 否（0） */
    NO("否", "0"),
    /** 是（1） */
    YES("是", "1");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
