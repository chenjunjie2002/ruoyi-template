package com.ruoyi.framework.config.properties;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.exception.ServiceException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 阿里云 OSS 配置。 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "oss")
public class OssProperties {
    /** 阿里云 OSS 存储桶所在地域。 */
    private String region;
    /** 存放业务文件的 OSS 存储桶名称。 */
    private String bucket;
    /** 公开资源访问域名，留空时使用上传地址。 */
    private String domain;
    /** 上传请求域名，留空时按存储桶和地域生成。 */
    private String uploadDomain;
    /** OSS 访问密钥标识。 */
    private String accessKeyId;
    /** OSS 访问签名密钥。 */
    private String accessKeySecret;

    /**
     * 检查地域、存储桶和访问凭据是否齐全。
     *
     * @return 必要配置均已填写时为 true
     */
    public boolean isConfigured() {
        return !StrUtil.hasBlank(region, bucket, accessKeyId, accessKeySecret);
    }

    /**
     * 优先使用自定义上传域名，否则按存储桶和地域拼接 OSS 地址。
     *
     * @return 带 HTTPS 协议的上传地址
     */
    public String getUploadHost() {
        if (!isConfigured()) {
            throw new ServiceException("OSS 配置不完整");
        }
        return "https://" + StrUtil.blankToDefault(uploadDomain, bucket + ".oss-" + region + ".aliyuncs.com");
    }

    /**
     * 优先使用公开资源域名，未指定时使用上传地址。
     *
     * @return 带 HTTPS 协议的资源地址
     */
    public String getResourceHost() {
        String uploadHost = getUploadHost();
        return StrUtil.isBlank(domain) ? uploadHost : "https://" + domain;
    }
}
