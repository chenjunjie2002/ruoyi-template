package com.ruoyi.common.enums;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 系统内置参数标志与默认字典项标志，对应字典 sys_yes_no。 */
@Getter
@AllArgsConstructor
public enum YesNo implements IEnums<String, String> {
    /** 是（Y） */
    YES("是", UserConstants.YES),
    /** 否（N） */
    NO("否", "N");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
