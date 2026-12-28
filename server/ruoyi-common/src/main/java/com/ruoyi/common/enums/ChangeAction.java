package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 变更记录的操作类型。 */
@Getter
@AllArgsConstructor
public enum ChangeAction implements IEnums<String, String> {
    /** 新增（create） */
    CREATE("新增", "create"),
    /** 修改（update） */
    UPDATE("修改", "update"),
    /** 删除（delete） */
    DELETE("删除", "delete"),
    /** 状态修改（status） */
    CHANGE_STATUS("状态修改", "status"),
    /** 重置密码（resetPassword） */
    RESET_PASSWORD("重置密码", "resetPassword"),
    /** 授权（grant） */
    GRANT("授权", "grant"),
    /** 取消授权（revoke） */
    REVOKE("取消授权", "revoke"),
    /** 数据权限（scope） */
    SCOPE("数据权限", "scope"),
    /** 导入（import） */
    IMPORT("导入", "import"),
    /** 保存排序（sort） */
    SORT("保存排序", "sort");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
