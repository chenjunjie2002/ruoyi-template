package com.ruoyi.common.enums;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 角色可以访问的数据范围。自定义范围由角色关联的部门确定。 */
@Getter
@AllArgsConstructor
public enum DataScopeType implements IEnums<String, String> {
    /** 全部数据权限（1） */
    ALL("全部数据权限", Constants.Dept.DATA_SCOPE_ALL),
    /** 自定数据权限（2） */
    CUSTOM("自定数据权限", Constants.Dept.DATA_SCOPE_CUSTOM),
    /** 本部门数据权限（3） */
    DEPT("本部门数据权限", Constants.Dept.DATA_SCOPE_DEPT),
    /** 本部门及以下数据权限（4） */
    DEPT_AND_CHILD("本部门及以下数据权限", Constants.Dept.DATA_SCOPE_DEPT_AND_CHILD),
    /** 仅本人数据权限（5） */
    SELF("仅本人数据权限", Constants.Dept.DATA_SCOPE_SELF);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
