package com.ruoyi.common.enums;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 权限树中的节点类别。 */
@Getter
@AllArgsConstructor
public enum MenuType implements IEnums<String, String> {
    /** 目录（M） */
    DIRECTORY("目录", UserConstants.TYPE_DIR),
    /** 菜单（C） */
    MENU("菜单", UserConstants.TYPE_MENU),
    /** 按钮（F） */
    BUTTON("按钮", UserConstants.TYPE_BUTTON);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
