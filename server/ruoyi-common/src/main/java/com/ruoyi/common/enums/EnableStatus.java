package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 部门、角色、菜单、岗位、字典及地区等记录的启停状态，对应字典 sys_normal_disable。 */
@Getter
@AllArgsConstructor
public enum EnableStatus implements IEnums<String, String> {
    /** 正常（0） */
    NORMAL("正常", "0"),
    /** 停用（1） */
    DISABLED("停用", "1");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
