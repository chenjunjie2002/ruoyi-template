package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Redis 最近一次后台保存快照的结果。 */
@Getter
@AllArgsConstructor
public enum RedisSaveStatus implements IEnums<String, String> {
    /** 成功（ok） */
    SUCCESS("成功", "ok"),
    /** 失败（err） */
    ERROR("失败", "err");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
