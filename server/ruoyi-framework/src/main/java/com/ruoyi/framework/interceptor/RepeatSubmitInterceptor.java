package com.ruoyi.framework.interceptor;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.annotation.RepeatSubmit;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.utils.ServletUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.lang.reflect.Method;

/**
 * 防止重复提交拦截器
 *
 * @author ruoyi
 */
@Component
public abstract class RepeatSubmitInterceptor implements HandlerInterceptor {
    /**
     * 校验标记了防重注解的方法，重复时直接写回失败提示。
     *
     * @param request 当前请求
     * @param response 用于写回重复提交提示的响应
     * @param handler 待调用的处理器
     * @return 应继续调用处理器时为 true
     * @throws Exception 检查重复提交或写入拦截响应失败时
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;
            Method method = handlerMethod.getMethod();
            RepeatSubmit annotation = method.getAnnotation(RepeatSubmit.class);
            if (annotation != null) {
                if (this.isRepeatSubmit(request, annotation)) {
                    R<Void> result = R.no(annotation.message());
                    ServletUtils.renderString(response, JSON.toJSONString(result));
                    return false;
                }
            }
            return true;
        } else {
            return true;
        }
    }

    /**
     * 按具体拦截策略判断本次请求是否重复。
     *
     * @param request 当前 HTTP 请求
     * @param annotation 方法声明的防重复提交规则
     * @return 符合重复条件时为 true
     */
    public abstract boolean isRepeatSubmit(HttpServletRequest request, RepeatSubmit annotation);
}
