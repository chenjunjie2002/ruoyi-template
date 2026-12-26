package com.ruoyi.framework.config.properties;

import com.ruoyi.common.constant.OperLogConstants;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 操作日志投递配置。仅 MQ 模式需要 NameServer。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ruoyi.oper-log")
public class OperLogProperties {
    private String mode = OperLogConstants.ASYNC;
    private String nameServer;
    private String topic = "ruoyi-oper-log";
}
