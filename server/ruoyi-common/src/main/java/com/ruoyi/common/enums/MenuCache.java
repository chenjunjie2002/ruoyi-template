package com.ruoyi.common.enums;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 切换菜单时是否保留页面组件。 */
@Getter
@AllArgsConstructor
public enum MenuCache implements IEnums<String, String> {
    /** 缓存（0） */
    CACHE("缓存", "0"),
    /** 不缓存（1） */
    NO_CACHE("不缓存", UserConstants.NO_CACHE);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
