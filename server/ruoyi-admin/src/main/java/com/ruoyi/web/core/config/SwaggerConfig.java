package com.ruoyi.web.core.config;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.config.RuoYiConfig;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

import java.util.List;

/**
 * OpenAPI 接口配置
 *
 * @author ruoyi
 */
@Configuration
public class SwaggerConfig {
    private static final String BEARER_AUTH = "bearerAuth";

    /**
     * 系统基础配置
     */
    @Autowired
    private RuoYiConfig ruoyiConfig;

    /**
     * 自定义的 OpenAPI 对象
     */
    @Bean
    public OpenAPI customOpenApi() {
        return new OpenAPI().components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .info(getApiInfo());
    }

    @Bean
    public OperationCustomizer anonymousOperations() {
        return (Operation operation, HandlerMethod handler) -> {
            if (handler.hasMethodAnnotation(Anonymous.class) || handler.getBeanType().isAnnotationPresent(Anonymous.class)) {
                operation.setSecurity(List.of());
            }
            return operation;
        };
    }

    /**
     * 添加摘要信息
     */
    public Info getApiInfo() {
        return new Info()
                .title(ruoyiConfig.getName() + " 接口文档")
                .description("业务接口统一使用 POST 和 JSON 请求体，无参数时提交 {}。文件导入与本地上传在 file 字段提交 Base64。")
                .contact(new Contact().name(ruoyiConfig.getName()))
                .version(ruoyiConfig.getVersion());
    }
}
