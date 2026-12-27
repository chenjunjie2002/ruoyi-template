package com.ruoyi.common.filter;

import org.springframework.http.HttpMethod;
import com.ruoyi.common.utils.StringUtils;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 防止XSS攻击的过滤器
 *
 * @author ruoyi
 */
public class XssFilter implements Filter {
    /**
     * 排除链接
     */
    public List<String> excludes = new ArrayList<String>();

    /**
     * 从过滤器初始化参数中读取免过滤路径。
     *
     * @param filterConfig 包含 excludes 的过滤器配置
     * @throws ServletException 过滤器初始化失败时
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        String tempExcludes = filterConfig.getInitParameter("excludes");
        if (StringUtils.isNotEmpty(tempExcludes)) {
            String[] urls = tempExcludes.split(",");
            excludes.addAll(Arrays.asList(urls));
        }
    }

    /**
     * 跳过排除路径和指定请求方法，对其他请求包装参数及 JSON 内容。
     *
     * @param request 原始请求
     * @param response 当前响应
     * @param chain 后续过滤器链
     * @throws IOException 读写请求、响应或执行下游过滤器时发生 I/O 错误
     * @throws ServletException 下游过滤器或 Servlet 处理请求失败时
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        if (handleExcludeURL(req, resp)) {
            chain.doFilter(request, response);
            return;
        }
        XssHttpServletRequestWrapper xssRequest = new XssHttpServletRequestWrapper((HttpServletRequest) request);
        chain.doFilter(xssRequest, response);
    }

    /**
     * 判断是否按请求方法或路径跳过内容清理。
     *
     * @param request 提供请求方法和路径的请求
     * @param response 当前 HTTP 响应
     * @return 无请求方法、GET、DELETE 或路径命中排除规则时为 true
     */
    private boolean handleExcludeURL(HttpServletRequest request, HttpServletResponse response) {
        String url = request.getServletPath();
        String method = request.getMethod();
        // GET DELETE 不过滤
        if (method == null || HttpMethod.GET.matches(method) || HttpMethod.DELETE.matches(method)) {
            return true;
        }
        return StringUtils.matches(url, excludes);
    }

    /** 结束内容过滤器的生命周期，无需释放额外资源。 */
    @Override
    public void destroy() {

    }
}