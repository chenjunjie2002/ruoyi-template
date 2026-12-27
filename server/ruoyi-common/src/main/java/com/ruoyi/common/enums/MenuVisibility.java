package com.ruoyi.common.enums;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 菜单在导航中的可见性，对应字典 sys_show_hide。 */
@Getter
@AllArgsConstructor
public enum MenuVisibility implements IEnums<String, String> {
    /** 显示（0） */
    VISIBLE("显示", UserConstants.MENU_VISIBLE),
    /** 隐藏（1） */
    HIDDEN("隐藏", UserConstants.MENU_HIDDEN);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
