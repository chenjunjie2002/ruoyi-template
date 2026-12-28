package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 发生变更的业务对象，区分字典类型和字典数据。 */
@Getter
@AllArgsConstructor
public enum ChangeObjectType implements IEnums<String, String> {
    /** 用户（user） */
    USER("用户", "user"),
    /** 角色（role） */
    ROLE("角色", "role"),
    /** 菜单（menu） */
    MENU("菜单", "menu"),
    /** 部门（dept） */
    DEPT("部门", "dept"),
    /** 岗位（post） */
    POST("岗位", "post"),
    /** 字典类型（dict） */
    DICT("字典类型", "dict"),
    /** 字典数据（data） */
    DATA("字典数据", "data"),
    /** 参数（config） */
    CONFIG("参数", "config"),
    /** 公告（notice） */
    NOTICE("公告", "notice");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
