package com.ruoyi.framework.security.filter;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.constant.FileConstants;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.framework.aspectj.LogAspect;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.io.output.TeeWriter;
import org.apache.tomcat.util.http.Parameters;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.ruoyi.common.constant.OperLogConstants.TRACE_ID;

/** 包装在 XSS 和可重复读过滤器之前，控制器选定 @Log 后才记录响应。 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@RequiredArgsConstructor
@Log4j2
public class OperLogFilter extends OncePerRequestFilter {
    private final LogAspect logs;
    private final ServerProperties server;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        ContentCachingRequestWrapper input = null;
        if (!FileConstants.isFileBody(request.getServletPath()) && LogAspect.isText(request.getContentType())
                && request.getContentLengthLong() != 0) {
            boolean form = HttpMethod.POST.matches(request.getMethod())
                    && StrUtil.startWithIgnoreCase(request.getContentType(), MediaType.APPLICATION_FORM_URLENCODED_VALUE);
            input = form ? new FormInput(request, server.getTomcat()) : new ContentCachingRequestWrapper(request);
        }
        capture(request, response, chain, input);
    }

    private void capture(HttpServletRequest request, HttpServletResponse response, FilterChain chain,
                         ContentCachingRequestWrapper input) throws ServletException, IOException {
        String oldTrace = MDC.get(TRACE_ID);
        LogAspect.CallContext previous = LogAspect.currentCall();
        Capture output = new Capture(request, response);
        try {
            chain.doFilter(input == null ? request : input, output);
        } catch (IOException | ServletException | RuntimeException ex) {
            output.failure = ex;
            throw ex;
        } finally {
            try {
                SysOperLog entry = (SysOperLog) request.getAttribute(LogAspect.REQUEST_LOG);
                if (entry != null) {
                    if (request.isAsyncStarted()) {
                        request.getAsyncContext().addListener(new AsyncListener() {
                            @Override
                            public void onComplete(AsyncEvent event) {
                                finish(request, input, output, entry);
                            }

                            @Override
                            public void onError(AsyncEvent event) {
                                output.failure = event.getThrowable();
                            }

                            @Override
                            public void onTimeout(AsyncEvent event) {
                                output.failure = new java.util.concurrent.TimeoutException();
                            }

                            @Override
                            public void onStartAsync(AsyncEvent event) {
                                event.getAsyncContext().addListener(this);
                            }
                        });
                    } else {
                        finish(request, input, output, entry);
                    }
                }
            } catch (RuntimeException e) {
                log.error("结束操作日志失败", e);
            } finally {
                LogAspect.setCall(previous);
                if (oldTrace == null) {
                    MDC.remove(TRACE_ID);
                } else {
                    MDC.put(TRACE_ID, oldTrace);
                }
            }
        }
    }

    private void finish(HttpServletRequest request, ContentCachingRequestWrapper input,
                        Capture output, SysOperLog entry) {
        try {
            if (input != null && entry.getRequestBody() == null) {
                entry.setRequestBody(StrUtil.emptyToNull(input.getContentAsString()));
            }
            entry.setChangeEventId((String) request.getAttribute(ChangeLogConstants.EVENT_ATTRIBUTE));
            entry.setHttpStatus(output.getStatus());
            Map<String, Collection<String>> headers = new LinkedHashMap<String, Collection<String>>();
            output.getHeaderNames().forEach((String key) -> headers.put(key, output.getHeaders(key)));
            entry.setResponseHeaders(logs.json(headers));
            entry.setJsonResult(output.body(logs));
        } catch (RuntimeException e) {
            log.warn("操作日志响应采集失败，编号 {}", entry.getId(), e);
        }
        logs.finish(entry, output.failure);
    }

    /**
     * POST 表单由容器解析后只剩参数，Spring 默认会合并 URL 查询串并重新编码。
     * 先缓存原字节，查询串沿用容器结果。表单继续使用 Tomcat 的解码器、字符集和参数上限。
     */
    private static final class FormInput extends ContentCachingRequestWrapper {
        private final int parameterLimit;
        private Map<String, String[]> parameters;
        private RuntimeException parseFailure;

        FormInput(HttpServletRequest request, ServerProperties.Tomcat config) {
            super(request, Math.toIntExact(config.getMaxHttpFormPostSize().toBytes()));
            parameterLimit = config.getMaxParameterCount();
        }

        @Override
        protected void handleContentOverflow(int limit) {
            throw new IllegalStateException("表单超过容器大小限制");
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            // Spring Security 可能在匹配控制层方法前访问参数。无注解时仅供正常参数绑定，不生成日志。
            if (parseFailure != null) {
                throw parseFailure;
            }
            if (parameters == null) {
                try {
                    parameters = readForm();
                } catch (RuntimeException e) {
                    parseFailure = e;
                    throw e;
                }
            }
            return parameters;
        }

        private Map<String, String[]> readForm() {
            try {
                getInputStream().transferTo(OutputStream.nullOutputStream());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            Parameters decoded = new Parameters();
            decoded.setLimit(parameterLimit);
            decoded.setCharset(Charset.forName(getCharacterEncoding()));
            getRequest().getParameterMap().forEach((String key, String[] values) -> {
                for (String value : values) {
                    decoded.addParameter(key, value);
                }
            });
            byte[] bytes = getContentAsByteArray();
            decoded.processParameters(bytes, 0, bytes.length);
            Map<String, String[]> result = new LinkedHashMap<String, String[]>();
            decoded.getParameterNames().asIterator().forEachRemaining((String key) -> result.put(key, decoded.getParameterValues(key)));
            return Collections.unmodifiableMap(result);
        }

        @Override
        public String getParameter(String key) {
            String[] values = getParameterValues(key);
            return values == null || values.length == 0 ? null : values[0];
        }

        @Override
        public String[] getParameterValues(String key) {
            return getParameterMap().get(key);
        }

        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.enumeration(getParameterMap().keySet());
        }
    }

    /** 数据直接写回原响应。只旁路复制文本，二进制与长连接只计量，避免缓存整个文件。 */
    private static final class Capture extends HttpServletResponseWrapper {
        private final HttpServletRequest request;
        private ByteArrayOutputStream text;
        private StringWriter characters;
        private ServletOutputStream stream;
        private PrintWriter writer;
        private long bytes;
        private Throwable failure;

        private Capture(HttpServletRequest request, HttpServletResponse response) {
            super(response);
            this.request = request;
        }

        private boolean recording() {
            return request.getAttribute(LogAspect.REQUEST_LOG) != null;
        }

        private boolean textResponse() {
            return LogAspect.isText(getContentType()) && StrUtil.isBlank(getHeader("Content-Disposition"));
        }

        @Override
        public PrintWriter getWriter() throws IOException {
            if (!recording() || !textResponse()) {
                return super.getWriter();
            }
            if (writer == null) {
                characters = new StringWriter();
                writer = new PrintWriter(new TeeWriter(super.getWriter(), characters));
            }
            return writer;
        }

        @Override
        public ServletOutputStream getOutputStream() throws IOException {
            if (!recording()) {
                return super.getOutputStream();
            }
            if (stream != null) {
                return stream;
            }
            ServletOutputStream target = super.getOutputStream();
            stream = new ServletOutputStream() {
                @Override
                public void write(int value) throws IOException {
                    target.write(value);
                    if (copyText()) {
                        text.write(value);
                    }
                    bytes++;
                }

                @Override
                public void write(byte[] data, int off, int len) throws IOException {
                    target.write(data, off, len);
                    if (copyText()) {
                        text.write(data, off, len);
                    }
                    bytes += len;
                }

                private boolean copyText() {
                    if (bytes == 0 && text == null && textResponse()) {
                        text = new ByteArrayOutputStream();
                    }
                    return text != null;
                }

                @Override
                public boolean isReady() { return target.isReady(); }

                @Override
                public void setWriteListener(WriteListener listener) { target.setWriteListener(listener); }

                @Override
                public void flush() throws IOException { target.flush(); }

                @Override
                public void close() throws IOException { target.close(); }
            };
            return stream;
        }

        @Override
        public void resetBuffer() {
            super.resetBuffer();
            clearCopy();
        }

        @Override
        public void reset() {
            super.reset();
            clearCopy();
            writer = null;
            stream = null;
            characters = null;
        }

        private void clearCopy() {
            bytes = 0;
            text = null;
            if (characters != null) {
                characters.getBuffer().setLength(0);
            }
        }

        private String body(LogAspect logs) {
            if (characters != null) {
                return characters.toString();
            }
            if (text != null) {
                Charset charset = StrUtil.containsIgnoreCase(getContentType(), "charset=")
                        ? Charset.forName(getCharacterEncoding()) : StandardCharsets.UTF_8;
                return text.toString(charset);
            }
            if (bytes == 0 && StrUtil.isBlank(getHeader("Content-Disposition"))) {
                return null;
            }
            return logs.fileInfo(getHeader("Content-Disposition"), getContentType(), bytes);
        }
    }
}
