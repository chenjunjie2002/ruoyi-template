package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 在线会话记录的连接状态。 */
@Getter
@AllArgsConstructor
public enum OnlineStatus implements IEnums<String, String> {
    /** 在线（on_line） */
    ONLINE("在线", "on_line"),
    /** 离线（off_line） */
    OFFLINE("离线", "off_line");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
