package com.ruoyi.common.enums;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 登录日志记录的认证结果，对应字典 sys_common_status。 */
@Getter
@AllArgsConstructor
public enum LoginStatus implements IEnums<String, String> {
    /** 成功（0） */
    SUCCESS("成功", Constants.SUCCESS),
    /** 失败（1） */
    FAILURE("失败", Constants.FAIL);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
