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
    DEFAULT("默认策略全局限流"),
    IP("根据请求者IP进行限流");

    @Getter
    private final String label;

    @Override
    public String getValue() {
        return name();
    }
}
