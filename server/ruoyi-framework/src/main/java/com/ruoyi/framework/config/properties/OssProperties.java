package com.ruoyi.framework.config.properties;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.exception.ServiceException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 阿里云 OSS 配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "oss")
public class OssProperties {
    private String region;
    private String bucket;
    private String domain;
    private String uploadDomain;
    private String accessKeyId;
    private String accessKeySecret;

    public boolean isConfigured() {
        return !StrUtil.hasBlank(region, bucket, accessKeyId, accessKeySecret);
    }

    public String getUploadHost() {
        if (!isConfigured()) {
            throw new ServiceException("OSS 配置不完整");
        }
        return "https://" + StrUtil.blankToDefault(uploadDomain, bucket + ".oss-" + region + ".aliyuncs.com");
    }

    public String getResourceHost() {
        String uploadHost = getUploadHost();
        return StrUtil.isBlank(domain) ? uploadHost : "https://" + domain;
    }
}
