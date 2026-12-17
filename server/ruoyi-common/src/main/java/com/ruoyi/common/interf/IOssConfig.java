package com.ruoyi.common.interf;

/** 文件业务只读取存储桶和访问地址，无需依赖框架模块或持有密钥。 */
public interface IOssConfig {
    boolean isConfigured();

    String getBucket();

    String getUploadHost();

    String getResourceHost();
}
