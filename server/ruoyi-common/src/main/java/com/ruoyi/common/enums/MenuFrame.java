package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 菜单是否打开外部链接。 */
@Getter
@AllArgsConstructor
public enum MenuFrame implements IEnums<String, String> {
    /** 是（0） */
    EXTERNAL("是", "0"),
    /** 否（1） */
    INTERNAL("否", "1");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
