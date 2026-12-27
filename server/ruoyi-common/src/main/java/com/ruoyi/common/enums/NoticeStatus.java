package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 通知公告的发布状态，对应字典 sys_notice_status。 */
@Getter
@AllArgsConstructor
public enum NoticeStatus implements IEnums<String, String> {
    /** 正常（0） */
    NORMAL("正常", "0"),
    /** 关闭（1） */
    CLOSED("关闭", "1");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
