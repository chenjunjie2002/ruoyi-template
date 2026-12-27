package com.ruoyi.framework.config.properties;

import com.ruoyi.common.constant.OperLogConstants;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 操作日志投递配置。仅 MQ 模式需要 NameServer。 */
@Data
@Component
@ConfigurationProperties(prefix = "ruoyi.oper-log")
public class OperLogProperties {
    /** 操作日志投递模式，默认在本地异步处理。 */
    private String mode = OperLogConstants.ASYNC;
    /** 使用消息队列投递时的 RocketMQ 名称服务地址。 */
    private String nameServer;
    /** 操作日志消息的生产和消费主题。 */
    private String topic = "ruoyi-oper-log";
}
