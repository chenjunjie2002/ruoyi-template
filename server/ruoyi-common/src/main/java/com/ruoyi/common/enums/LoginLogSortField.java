package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 登录日志列表与导出支持的排序字段。 */
@Getter
@AllArgsConstructor
public enum LoginLogSortField implements IEnums<String, String> {
    /** 登录账号（userName） */
    USER_NAME("登录账号", "userName"),
    /** 登录时间（loginTime） */
    LOGIN_TIME("登录时间", "loginTime");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 登录日志的 orderByColumn 参数 */
    private final String value;
}
