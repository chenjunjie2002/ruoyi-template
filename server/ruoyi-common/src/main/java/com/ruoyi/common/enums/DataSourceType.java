package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据源
 *
 * @author ruoyi
 */
@AllArgsConstructor
public enum DataSourceType implements IEnums<String, String> {
    MASTER("主库"),
    SLAVE("从库");

    @Getter
    private final String label;

    @Override
    public String getValue() {
        return name();
    }
}
