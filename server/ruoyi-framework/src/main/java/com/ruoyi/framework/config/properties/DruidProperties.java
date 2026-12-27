package com.ruoyi.framework.config.properties;

import com.alibaba.druid.pool.DruidDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * druid 配置属性
 *
 * @author ruoyi
 */
@Configuration
public class DruidProperties {
    /** 连接池初始化时创建的连接数。 */
    @Value("${spring.datasource.druid.initialSize}")
    private int initialSize;

    /** 连接池保留的最少空闲连接数。 */
    @Value("${spring.datasource.druid.minIdle}")
    private int minIdle;

    /** 连接池允许同时借出的最大连接数。 */
    @Value("${spring.datasource.druid.maxActive}")
    private int maxActive;

    /** 获取连接的最长等待时间，单位为毫秒。 */
    @Value("${spring.datasource.druid.maxWait}")
    private int maxWait;

    /** 建立数据库连接的超时时间，单位为毫秒。 */
    @Value("${spring.datasource.druid.connectTimeout}")
    private int connectTimeout;

    /** 数据库网络读写超时时间，单位为毫秒。 */
    @Value("${spring.datasource.druid.socketTimeout}")
    private int socketTimeout;

    /** 空闲连接检测间隔，单位为毫秒。 */
    @Value("${spring.datasource.druid.timeBetweenEvictionRunsMillis}")
    private int timeBetweenEvictionRunsMillis;

    /** 空闲连接可被回收前的最短空闲时间，单位为毫秒。 */
    @Value("${spring.datasource.druid.minEvictableIdleTimeMillis}")
    private int minEvictableIdleTimeMillis;

    /** 空闲连接允许保留的最长空闲时间，单位为毫秒。 */
    @Value("${spring.datasource.druid.maxEvictableIdleTimeMillis}")
    private int maxEvictableIdleTimeMillis;

    /** 检测连接有效性时执行的查询语句。 */
    @Value("${spring.datasource.druid.validationQuery}")
    private String validationQuery;

    /** 是否在获取空闲时间较长的连接时校验有效性。 */
    @Value("${spring.datasource.druid.testWhileIdle}")
    private boolean testWhileIdle;

    /** 是否在每次借出连接前执行有效性检查。 */
    @Value("${spring.datasource.druid.testOnBorrow}")
    private boolean testOnBorrow;

    /** 是否在每次归还连接时执行有效性检查。 */
    @Value("${spring.datasource.druid.testOnReturn}")
    private boolean testOnReturn;

    /**
     * 将连接池容量、等待时长、空闲回收和连接检查策略应用到数据源。
     *
     * @param datasource 待配置的 Druid 数据源
     * @return 应用连接池参数后的原数据源
     */
    public DruidDataSource dataSource(DruidDataSource datasource) {
        // 设置连接池创建、保留和借出的连接数。
        datasource.setInitialSize(initialSize);
        datasource.setMaxActive(maxActive);
        datasource.setMinIdle(minIdle);

        // 限制获取连接的等待时间。
        datasource.setMaxWait(maxWait);

        // 限制驱动建立数据库连接的时间。
        datasource.setConnectTimeout(connectTimeout);

        // 限制网络读写等待时间。
        datasource.setSocketTimeout(socketTimeout);

        // 设置空闲连接的检测周期。
        datasource.setTimeBetweenEvictionRunsMillis(timeBetweenEvictionRunsMillis);

        // 控制空闲连接的回收时间范围。
        datasource.setMinEvictableIdleTimeMillis(minEvictableIdleTimeMillis);
        datasource.setMaxEvictableIdleTimeMillis(maxEvictableIdleTimeMillis);

        // 指定探测连接有效性的查询语句，供下列检查使用。
        datasource.setValidationQuery(validationQuery);
        // 借出空闲时间超过检测周期的连接时执行探测。
        datasource.setTestWhileIdle(testWhileIdle);
        // 按配置在每次借出连接时检查。
        datasource.setTestOnBorrow(testOnBorrow);
        // 按配置在每次归还连接时检查。
        datasource.setTestOnReturn(testOnReturn);
        return datasource;
    }
}
