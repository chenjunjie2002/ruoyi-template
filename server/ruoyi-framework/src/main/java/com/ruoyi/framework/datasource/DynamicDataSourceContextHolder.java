package com.ruoyi.framework.datasource;

import lombok.extern.log4j.Log4j2;


/**
 * 数据源切换处理
 *
 * @author ruoyi
 */
@Log4j2
public class DynamicDataSourceContextHolder {
    /**
     * 当前线程选择的数据源路由键，线程之间相互隔离。
     *
     * @see com.ruoyi.common.enums.DataSourceType
     */
    private static final ThreadLocal<String> CONTEXT_HOLDER = new ThreadLocal<String>();

    /**
     * 为当前线程指定数据源。
     *
     * @param dsType 目标数据源路由键
     * @see com.ruoyi.common.enums.DataSourceType
     */
    public static void setDataSourceType(String dsType) {
        log.info("切换到{}数据源", dsType);
        CONTEXT_HOLDER.set(dsType);
    }

    /**
     * 读取当前线程绑定的数据源名称。
     *
     * @return 当前路由键，尚未指定时为 null
     * @see com.ruoyi.common.enums.DataSourceType
     */
    public static String getDataSourceType() {
        return CONTEXT_HOLDER.get();
    }

    /**
     * 清空数据源变量
     */
    public static void clearDataSourceType() {
        CONTEXT_HOLDER.remove();
    }
}
