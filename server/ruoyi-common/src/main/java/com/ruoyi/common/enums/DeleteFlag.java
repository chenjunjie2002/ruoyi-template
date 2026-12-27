package com.ruoyi.common.enums;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 业务记录的逻辑删除标记。 */
@Getter
@AllArgsConstructor
public enum DeleteFlag implements IEnums<String, String> {
    /** 有效（0） */
    ACTIVE("有效", Constants.NOT_DELETED),
    /** 已删除（1） */
    DELETED("已删除", Constants.DELETED);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
