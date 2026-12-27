package com.ruoyi.common.filter;

import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.utils.StringUtils;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;

import java.io.IOException;

/**
 * Repeatable 过滤器
 *
 * @author ruoyi
 */
public class RepeatableFilter implements Filter {
    /**
     * 初始化请求体重复读取过滤器，无需额外参数。
     *
     * @param filterConfig 容器提供的过滤器配置
     * @throws ServletException 过滤器初始化失败时
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {

    }

    /**
     * 为普通 JSON 请求缓存请求体，文件上传和 Excel 导入直接透传。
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
        ServletRequest requestWrapper = null;
        // 文件请求由 Jackson 直接从带上限的输入流解码，避免再缓存整个 Base64 请求体。
        if (request instanceof HttpServletRequest httpRequest
                && !FileConstants.isFileBody(httpRequest.getServletPath())
                && StringUtils.startsWithIgnoreCase(request.getContentType(), MediaType.APPLICATION_JSON_VALUE)) {
            requestWrapper = new RepeatedlyRequestWrapper(httpRequest, response);
        }
        if (null == requestWrapper) {
            chain.doFilter(request, response);
        } else {
            chain.doFilter(requestWrapper, response);
        }
    }

    /** 结束请求体过滤器的生命周期，请求缓存随请求释放。 */
    @Override
    public void destroy() {

    }
}
