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
    /** 主库 */
    MASTER("主库"),
    /** 从库 */
    SLAVE("从库");

    /** 枚举项的中文显示名称 */
    @Getter
    private final String label;

    /**
     * 读取数据源路由标识。
     *
     * @return 主库或从库对应的枚举名称
     */
    @Override
    public String getValue() {
        return name();
    }
}
