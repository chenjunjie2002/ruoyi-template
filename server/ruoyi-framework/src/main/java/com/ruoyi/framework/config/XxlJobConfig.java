package com.ruoyi.framework.config;

import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.config.properties.XxlJobProperties;
import com.ruoyi.system.service.ISysHolidayService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.executor.impl.XxlJobSpringExecutor;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

import java.time.Year;

import static com.ruoyi.common.constant.HolidayConstants.SYNC_JOB;
import static com.ruoyi.common.constant.HolidayConstants.TIME_ZONE;

/** 初始化 XXL-JOB 执行器并提供节假日同步任务入口。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "xxl.job", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(XxlJobProperties.class)
@RequiredArgsConstructor
public class XxlJobConfig {
    /** 定时同步节假日排班的日历服务。 */
    private final ISysHolidayService holidayService;

    /**
     * 将调度中心、执行器标识和通信参数应用到 XXL-JOB 执行器。
     *
     * @param properties 调度中心及执行器配置
     * @return 由 Spring 管理的任务执行器
     */
    @Bean
    public XxlJobSpringExecutor xxlJobExecutor(XxlJobProperties properties) {
        XxlJobSpringExecutor executor = new XxlJobSpringExecutor();
        executor.setAdminAddresses(properties.getAdminAddresses());
        executor.setAccessToken(properties.getAccessToken());
        executor.setAppname(properties.getAppname());
        executor.setAddress(properties.getAddress());
        executor.setPort(properties.getPort());
        executor.setLogPath(properties.getLogPath());
        executor.setGlueEnabled(false);
        return executor;
    }

    /** 由原生调度中心每日触发。下一年度尚未发布时仍保留当年更新。 */
    @XxlJob(SYNC_JOB)
    @Description("节假日同步")
    public void syncHolidays() {
        int year = Year.now(TIME_ZONE).getValue();
        holidayService.refreshYear(year);
        XxlJobHelper.log("{} 年节假日安排已更新", year);
        try {
            holidayService.refreshYear(year + 1);
            XxlJobHelper.log("{} 年节假日安排已更新", year + 1);
        } catch (ServiceException ex) {
            if (!ErrorCodeEnums.HOLIDAY_UNPUBLISHED.getValue().equals(ex.getCode())) {
                throw ex;
            }
            XxlJobHelper.log("{} 年安排尚未发布", year + 1);
        }
    }
}
