package com.ruoyi.common.enums;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 发起数据变更的功能。可选项受查询权限限制。 */
@Getter
@AllArgsConstructor
public enum ChangeSource implements IEnums<String, String> {
    /** 用户管理（user） */
    USER("用户管理", ChangeLogConstants.USER),
    /** 角色管理（role） */
    ROLE("角色管理", ChangeLogConstants.ROLE),
    /** 菜单管理（menu） */
    MENU("菜单管理", ChangeLogConstants.MENU),
    /** 部门管理（dept） */
    DEPT("部门管理", ChangeLogConstants.DEPT),
    /** 岗位管理（post） */
    POST("岗位管理", ChangeLogConstants.POST),
    /** 字典管理（dict） */
    DICT("字典管理", ChangeLogConstants.DICT),
    /** 参数设置（config） */
    CONFIG("参数设置", ChangeLogConstants.CONFIG),
    /** 通知公告（notice） */
    NOTICE("通知公告", ChangeLogConstants.NOTICE);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
