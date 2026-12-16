package com.ruoyi.framework.config;

import cn.hutool.core.util.StrUtil;
import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.aliyun.oss.common.comm.SignVersion;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.ServletUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * 服务相关配置
 * 
 * @author ruoyi
 */
@Component
public class ServerConfig
{
    @Getter
    @Value("${oss.region}")
    private String region;

    @Getter
    @Value("${oss.bucket}")
    private String bucket;

    @Value("${oss.domain}")
    private String domain;

    @Value("${oss.upload-domain}")
    private String uploadDomain;

    @Getter
    @Value("${oss.access-key-id}")
    private String accessKeyId;

    @Value("${oss.access-key-secret}")
    private String accessKeySecret;

    public String getUploadHost()
    {
        if (StrUtil.hasBlank(region, bucket, accessKeyId, accessKeySecret))
        {
            throw new ServiceException("OSS 配置不完整");
        }
        return "https://" + StrUtil.blankToDefault(uploadDomain, bucket + ".oss-" + region + ".aliyuncs.com");
    }

    public String getResourceHost()
    {
        String uploadHost = getUploadHost();
        return StrUtil.isBlank(domain) ? uploadHost : "https://" + domain;
    }

    @Lazy
    @Bean(destroyMethod = "shutdown")
    public OSS ossClient()
    {
        ClientBuilderConfiguration config = new ClientBuilderConfiguration();
        config.setSignatureVersion(SignVersion.V4);
        return OSSClientBuilder.create()
                .endpoint("https://oss-" + region + ".aliyuncs.com")
                .region(region)
                .credentialsProvider(new DefaultCredentialProvider(accessKeyId, accessKeySecret))
                .clientConfiguration(config)
                .build();
    }

    /**
     * 获取完整的请求路径，包括：域名，端口，上下文访问路径
     * 
     * @return 服务地址
     */
    public String getUrl()
    {
        HttpServletRequest request = ServletUtils.getRequest();
        return getDomain(request);
    }

    public static String getDomain(HttpServletRequest request)
    {
        StringBuffer url = request.getRequestURL();
        String contextPath = request.getServletContext().getContextPath();
        return url.delete(url.length() - request.getRequestURI().length(), url.length()).append(contextPath).toString();
    }
}
