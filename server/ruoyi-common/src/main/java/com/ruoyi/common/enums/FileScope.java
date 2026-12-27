package com.ruoyi.common.enums;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 文件列表在当前用户权限内的查询范围。 */
@Getter
@AllArgsConstructor
public enum FileScope implements IEnums<String, String> {
    /** 全部（all） */
    ALL("全部", "all"),
    /** 我的（mine） */
    MINE("我的", FileConstants.MINE),
    /** 已引用（business） */
    REFERENCED("已引用", FileConstants.REFERENCED),
    /** 未引用（unused） */
    UNUSED("未引用", FileConstants.UNUSED),
    /** 回收站（trash） */
    TRASH("回收站", FileConstants.TRASH);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
