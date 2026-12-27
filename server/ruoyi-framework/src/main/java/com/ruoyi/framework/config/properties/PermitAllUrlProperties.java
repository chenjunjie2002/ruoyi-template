package com.ruoyi.framework.config.properties;

import com.ruoyi.common.annotation.Anonymous;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.*;

/**
 * 设置Anonymous注解允许匿名访问的url
 *
 * @author ruoyi
 */
@Configuration
public class PermitAllUrlProperties implements InitializingBean, ApplicationContextAware {
    /** 用于查找请求映射处理器的应用上下文。 */
    private ApplicationContext applicationContext;

    /** 允许匿名访问的请求路径模式。 */
    @Getter
    @Setter
    private List<String> urls = new ArrayList<String>();

    /** 扫描 MVC 映射，汇总控制器或方法允许匿名访问的路径。 */
    @Override
    public void afterPropertiesSet() {
        RequestMappingHandlerMapping mapping = applicationContext.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> map = mapping.getHandlerMethods();

        map.forEach((RequestMappingInfo info, HandlerMethod handler) -> {
            if (AnnotationUtils.findAnnotation(handler.getMethod(), Anonymous.class) != null
                    || AnnotationUtils.findAnnotation(handler.getBeanType(), Anonymous.class) != null) {
                urls.addAll(info.getPatternValues());
            }
        });
    }

    /**
     * 保存用于读取 MVC 映射的应用上下文。
     *
     * @param context 当前 Spring 上下文
     * @throws BeansException 初始化 Spring 容器回调失败时
     */
    @Override
    public void setApplicationContext(ApplicationContext context) throws BeansException {
        this.applicationContext = context;
    }

}
