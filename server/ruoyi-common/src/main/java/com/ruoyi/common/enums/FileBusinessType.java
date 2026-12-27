package com.ruoyi.common.enums;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 引用文件的业务记录类型。 */
@Getter
@AllArgsConstructor
public enum FileBusinessType implements IEnums<String, String> {
    /** 用户头像（avatar） */
    AVATAR("用户头像", FileConstants.AVATAR),
    /** 公告图片（notice） */
    NOTICE("公告图片", FileConstants.NOTICE);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
