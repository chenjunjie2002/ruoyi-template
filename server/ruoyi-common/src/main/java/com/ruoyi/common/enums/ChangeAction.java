package com.ruoyi.common.enums;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 变更记录的操作类型。 */
@Getter
@AllArgsConstructor
public enum ChangeAction implements IEnums<String, String> {
    /** 新增（create） */
    CREATE("新增", ChangeLogConstants.CREATE),
    /** 修改（update） */
    UPDATE("修改", ChangeLogConstants.UPDATE),
    /** 删除（delete） */
    DELETE("删除", ChangeLogConstants.DELETE),
    /** 状态修改（status） */
    CHANGE_STATUS("状态修改", ChangeLogConstants.CHANGE_STATUS),
    /** 重置密码（resetPassword） */
    RESET_PASSWORD("重置密码", ChangeLogConstants.RESET_PASSWORD),
    /** 授权（grant） */
    GRANT("授权", ChangeLogConstants.GRANT),
    /** 取消授权（revoke） */
    REVOKE("取消授权", ChangeLogConstants.REVOKE),
    /** 数据权限（scope） */
    SCOPE("数据权限", ChangeLogConstants.SCOPE),
    /** 导入（import） */
    IMPORT("导入", ChangeLogConstants.IMPORT),
    /** 保存排序（sort） */
    SORT("保存排序", ChangeLogConstants.SORT);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
