package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 限流类型
 *
 * @author ruoyi
 */

@AllArgsConstructor
public enum LimitType implements IEnums<String, String> {
    /** 默认策略全局限流 */
    DEFAULT("默认策略全局限流"),
    /** 根据请求者IP进行限流 */
    IP("根据请求者IP进行限流");

    /** 枚举项的中文显示名称 */
    @Getter
    private final String label;

    /**
     * 读取限流维度的标识。
     *
     * @return 当前限流类型的枚举名称
     */
    @Override
    public String getValue() {
        return name();
    }
}
