package com.ruoyi.framework.security.context;

import org.springframework.security.core.Authentication;

/**
 * 身份验证信息
 *
 * @author ruoyi
 */
public class AuthenticationContextHolder {
    /** 当前线程暂存的认证请求。 */
    private static final ThreadLocal<Authentication> contextHolder = new ThreadLocal<Authentication>();

    /**
     * 读取当前线程正在校验的身份凭据。
     *
     * @return 认证请求，未绑定时为 null
     */
    public static Authentication getContext() {
        return contextHolder.get();
    }

    /**
     * 为当前认证流程暂存登录凭据。
     *
     * @param context 本次登录的认证请求
     */
    public static void setContext(Authentication context) {
        contextHolder.set(context);
    }

    /** 在认证结束后清理线程中的临时凭据。 */
    public static void clearContext() {
        contextHolder.remove();
    }
}
