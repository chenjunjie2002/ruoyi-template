package com.ruoyi.common.enums;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 发生变更的业务对象，区分字典类型和字典数据。 */
@Getter
@AllArgsConstructor
public enum ChangeObjectType implements IEnums<String, String> {
    /** 用户（user） */
    USER("用户", ChangeLogConstants.USER),
    /** 角色（role） */
    ROLE("角色", ChangeLogConstants.ROLE),
    /** 菜单（menu） */
    MENU("菜单", ChangeLogConstants.MENU),
    /** 部门（dept） */
    DEPT("部门", ChangeLogConstants.DEPT),
    /** 岗位（post） */
    POST("岗位", ChangeLogConstants.POST),
    /** 字典类型（dict） */
    DICT("字典类型", ChangeLogConstants.DICT),
    /** 字典数据（data） */
    DATA("字典数据", ChangeLogConstants.DATA),
    /** 参数（config） */
    CONFIG("参数", ChangeLogConstants.CONFIG),
    /** 公告（notice） */
    NOTICE("公告", ChangeLogConstants.NOTICE);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
