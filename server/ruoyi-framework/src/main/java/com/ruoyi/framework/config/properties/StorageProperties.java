package com.ruoyi.framework.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 本地文件服务和 MinIO、腾讯云 COS 的存储连接配置。 */
@Getter
@Setter
@Component
@ConfigurationProperties("storage")
public class StorageProperties {
    /** 客户端访问本地文件接口的服务地址。 */
    private String localUrl;
    /** MinIO 对象存储配置。 */
    private Minio minio;
    /** 腾讯云 COS 对象存储配置。 */
    private Cos cos;

    /** MinIO 对象存储的服务端点、存储桶和访问凭据。 */
    @Getter
    @Setter
    public static class Minio {
        /** MinIO 服务端点。 */
        private String endpoint;
        /** 存放业务文件的存储桶名称。 */
        private String bucket;
        /** MinIO 访问密钥标识。 */
        private String accessKey;
        /** MinIO 请求签名密钥。 */
        private String secretKey;
        /** 存储桶所在区域。 */
        private String region;
    }

    /** 腾讯云 COS 存储桶、地域和访问凭据。 */
    @Getter
    @Setter
    public static class Cos {
        /** 包含应用标识的 COS 存储桶名称。 */
        private String bucket;
        /** 存储桶所在地域。 */
        private String region;
        /** 腾讯云访问密钥标识。 */
        private String secretId;
        /** 腾讯云请求签名密钥。 */
        private String secretKey;
    }
}
