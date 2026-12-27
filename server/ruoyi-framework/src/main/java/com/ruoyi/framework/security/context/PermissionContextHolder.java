package com.ruoyi.framework.security.context;

import cn.hutool.core.convert.Convert;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** 请求内的鉴权标识随请求结束销毁，异步任务只传递标识本身。 */
public class PermissionContextHolder {
    private static final String PERMISSION_CONTEXT_ATTRIBUTES = "PERMISSION_CONTEXT";
    private static final ThreadLocal<String> ASYNC_PERMISSION = new ThreadLocal<String>();

    public static void setContext(String permission) {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request != null) {
            request.setAttribute(PERMISSION_CONTEXT_ATTRIBUTES, permission, RequestAttributes.SCOPE_REQUEST);
        } else if (permission == null) {
            ASYNC_PERMISSION.remove();
        } else {
            ASYNC_PERMISSION.set(permission);
        }
    }

    public static String getContext() {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request == null) {
            return ASYNC_PERMISSION.get();
        }
        return Convert.toStr(request.getAttribute(PERMISSION_CONTEXT_ATTRIBUTES, RequestAttributes.SCOPE_REQUEST));
    }
}
