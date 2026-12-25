package com.ruoyi.framework.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties("storage")
public class StorageProperties {
    private String localUrl;
    private Minio minio;
    private Cos cos;

    @Getter
    @Setter
    public static class Minio {
        private String endpoint;
        private String bucket;
        private String accessKey;
        private String secretKey;
        private String region;
    }

    @Getter
    @Setter
    public static class Cos {
        private String bucket;
        private String region;
        private String secretId;
        private String secretKey;
    }
}
