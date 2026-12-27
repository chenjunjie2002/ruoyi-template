package com.ruoyi.framework.config;

import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.aliyun.oss.common.comm.SignVersion;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.framework.config.properties.OssProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * 服务相关配置
 *
 * @author ruoyi
 */
@Component
public class ServerConfig {
    /**
     * 按配置的地域和凭据创建使用 V4 签名的 OSS 客户端。
     *
     * @param properties 阿里云存储访问配置
     * @return 可执行对象存储操作的客户端
     */
    @Lazy
    @ConditionalOnProperty(name = "storage.type", havingValue = "oss", matchIfMissing = true)
    @Bean(destroyMethod = "shutdown")
    public OSS ossClient(OssProperties properties) {
        String region = properties.getRegion();
        ClientBuilderConfiguration config = new ClientBuilderConfiguration();
        config.setSignatureVersion(SignVersion.V4);
        return OSSClientBuilder.create()
                .endpoint("https://oss-" + region + ".aliyuncs.com")
                .region(region)
                .credentialsProvider(new DefaultCredentialProvider(properties.getAccessKeyId(), properties.getAccessKeySecret()))
                .clientConfiguration(config)
                .build();
    }

    /**
     * 获取完整的请求路径，包括：域名，端口，上下文访问路径
     *
     * @return 服务地址
     */
    public String getUrl() {
        HttpServletRequest request = ServletUtils.getRequest();
        return getDomain(request);
    }

    /**
     * 截去请求 URI 并保留部署上下文路径。
     *
     * @param request 当前 HTTP 请求
     * @return 包含协议、主机、端口和上下文的服务根地址
     */
    public static String getDomain(HttpServletRequest request) {
        StringBuffer url = request.getRequestURL();
        String contextPath = request.getServletContext().getContextPath();
        return url.delete(url.length() - request.getRequestURI().length(), url.length()).append(contextPath).toString();
    }
}
