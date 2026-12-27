package com.ruoyi.framework.config.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** XXL-JOB 执行器注册、通信和日志配置。 */
@Getter
@Setter
@Validated
@ConfigurationProperties("xxl.job")
public class XxlJobProperties {
    /** XXL-JOB 调度中心地址列表。 */
    @NotBlank
    private String adminAddresses;
    /** 执行器与调度中心通信使用的访问令牌。 */
    @NotBlank
    private String accessToken;
    /** 执行器注册到调度中心的应用名称。 */
    @NotBlank
    private String appname;
    /** 执行器对外注册的访问地址。 */
    private String address;
    /** 执行器接收调度请求的监听端口。 */
    @Min(1)
    @Max(65535)
    private int port;
    /** 执行器保存任务日志的目录。 */
    @NotBlank
    private String logPath;
}
