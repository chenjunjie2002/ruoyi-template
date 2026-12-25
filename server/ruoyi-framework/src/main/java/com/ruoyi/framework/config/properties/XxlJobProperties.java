package com.ruoyi.framework.config.properties;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties("xxl.job")
public class XxlJobProperties {
    @NotBlank
    private String adminAddresses;
    @NotBlank
    private String accessToken;
    @NotBlank
    private String appname;
    private String address;
    @Min(1)
    @Max(65535)
    private int port;
    @NotBlank
    private String logPath;
}
