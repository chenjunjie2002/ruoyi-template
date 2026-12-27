package com.ruoyi.common.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 防盗链过滤器
 *
 * @author ruoyi
 */
public class RefererFilter implements Filter {
    /**
     * 允许的域名列表
     */
    public List<String> allowedDomains;

    /**
     * 从过滤器配置读取允许的来源域名。
     *
     * @param filterConfig 包含 allowedDomains 的初始化配置
     * @throws ServletException 过滤器初始化失败时
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String domains = filterConfig.getInitParameter("allowedDomains");
        this.allowedDomains = Arrays.asList(domains.split(","));
    }

    /**
     * 检查 Referer 是否包含允许的域名，缺失或不匹配时返回 403。
     *
     * @param request 资源请求
     * @param response 用于拒绝访问的响应
     * @param chain 校验通过后继续执行的过滤器链
     * @throws IOException 读写请求、响应或执行下游过滤器时发生 I/O 错误
     * @throws ServletException 下游过滤器或 Servlet 处理请求失败时
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String referer = req.getHeader("Referer");

        // 如果Referer为空，拒绝访问
        if (referer == null || referer.isEmpty()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied: Referer header is required");
            return;
        }

        // 检查Referer是否在允许的域名列表中
        boolean allowed = false;
        for (String domain : allowedDomains) {
            if (referer.contains(domain)) {
                allowed = true;
                break;
            }
        }

        // 根据检查结果决定是否放行
        if (allowed) {
            chain.doFilter(request, response);
        } else {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied: Referer '" + referer + "' is not allowed");
        }
    }

    /** 结束来源校验过滤器的生命周期，无需释放额外资源。 */
    @Override
    public void destroy() {

    }
}