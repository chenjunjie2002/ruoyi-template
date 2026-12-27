package com.ruoyi.framework.security.context;

import cn.hutool.core.convert.Convert;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** 请求内的鉴权标识随请求结束销毁，异步任务只传递标识本身。 */
public class PermissionContextHolder {
    /** 存放当前请求鉴权标识的属性名。 */
    private static final String PERMISSION_CONTEXT_ATTRIBUTES = "PERMISSION_CONTEXT";
    /** 异步线程继承的鉴权标识。 */
    private static final ThreadLocal<String> ASYNC_PERMISSION = new ThreadLocal<String>();

    /**
     * 保存当前鉴权标识，有请求时写入请求作用域，否则使用异步线程上下文。
     *
     * @param permission 当前权限标识，传 null 时清除
     */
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

    /**
     * 读取当前请求或异步任务绑定的鉴权标识。
     *
     * @return 用于数据范围校验的权限标识，未绑定时为 null
     */
    public static String getContext() {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request == null) {
            return ASYNC_PERMISSION.get();
        }
        return Convert.toStr(request.getAttribute(PERMISSION_CONTEXT_ATTRIBUTES, RequestAttributes.SCOPE_REQUEST));
    }
}
