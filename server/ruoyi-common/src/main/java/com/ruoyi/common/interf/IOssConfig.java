package com.ruoyi.common.interf;

/** 文件业务只读取存储桶、地址和签名标识，签名密钥由框架中的 OSS 客户端保管。 */
public interface IOssConfig {
    boolean isConfigured();

    String getBucket();

    String getRegion();

    String getAccessKeyId();

    String getUploadHost();

    String getResourceHost();
}
