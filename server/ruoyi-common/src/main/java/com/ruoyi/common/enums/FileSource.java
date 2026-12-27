package com.ruoyi.common.enums;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 存储对象的上传来源。 */
@Getter
@AllArgsConstructor
public enum FileSource implements IEnums<String, String> {
    /** 资源中心（resource） */
    RESOURCE("资源中心", FileConstants.RESOURCE),
    /** 通用附件（attachment） */
    ATTACHMENT("通用附件", FileConstants.ATTACHMENT),
    /** 用户头像（avatar） */
    AVATAR("用户头像", FileConstants.AVATAR),
    /** 公告图片（notice） */
    NOTICE("公告图片", FileConstants.NOTICE);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
