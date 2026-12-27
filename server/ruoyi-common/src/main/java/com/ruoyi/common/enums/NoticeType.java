package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 通知公告的类别，对应字典 sys_notice_type。 */
@Getter
@AllArgsConstructor
public enum NoticeType implements IEnums<String, String> {
    /** 通知（1） */
    NOTIFICATION("通知", "1"),
    /** 公告（2） */
    ANNOUNCEMENT("公告", "2");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
