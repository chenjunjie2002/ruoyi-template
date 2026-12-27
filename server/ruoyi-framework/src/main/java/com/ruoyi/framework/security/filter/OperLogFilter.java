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
    /** 负责补全并提交操作日志的切面。 */
    private final LogAspect logs;
    /** 提供表单大小及参数数量上限的服务器配置。 */
    private final ServerProperties server;

    /**
     * 包装请求与响应以采集操作日志，对表单参数和文件正文分别处理。
     *
     * @param request 当前 HTTP 请求
     * @param response 原始 HTTP 响应
     * @param chain 后续过滤器链
     * @throws ServletException 下游过滤器或 Servlet 处理请求失败时
     * @throws IOException 读写请求、响应或执行下游过滤器时发生 I/O 错误
     */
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

    /**
     * 执行过滤器链，在同步结束或异步完成时写入操作日志并恢复原调用上下文。
     *
     * @param request 发起调用的请求
     * @param response 客户端响应
     * @param chain 后续过滤器链
     * @param input 用于回读请求正文的缓存包装器
     * @throws ServletException 下游过滤器或 Servlet 处理请求失败时
     * @throws IOException 读写请求、响应或执行下游过滤器时发生 I/O 错误
     */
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
                            /**
                             * 在异步处理完成后补齐操作日志。
                             *
                             * @param event 异步请求完成事件
                             */
                            @Override
                            public void onComplete(AsyncEvent event) {
                                finish(request, input, output, entry);
                            }

                            /**
                             * 保存异步处理异常供完成时记录。
                             *
                             * @param event 携带异常的异步事件
                             */
                            @Override
                            public void onError(AsyncEvent event) {
                                output.failure = event.getThrowable();
                            }

                            /**
                             * 将异步请求超时记为本次响应的失败原因。
                             *
                             * @param event 异步超时事件
                             */
                            @Override
                            public void onTimeout(AsyncEvent event) {
                                output.failure = new java.util.concurrent.TimeoutException();
                            }

                            /**
                             * 在新一轮异步处理中重新注册当前监听器。
                             *
                             * @param event 新异步周期的启动事件
                             */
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

    /**
     * 将请求和响应内容及处理异常补充到已登记的操作日志。
     *
     * @param request 携带日志标记的请求
     * @param input 请求正文缓存
     * @param output 保存响应副本及异常的包装器
     * @param entry 待完成的操作日志
     */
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
        /** 查询串和表单合计允许解析的参数数量。 */
        private final int parameterLimit;
        /** 首次解析后缓存的表单和查询参数。 */
        private Map<String, String[]> parameters;
        /** 首次解析的异常，防止失败后重复消费请求流。 */
        private RuntimeException parseFailure;

        /**
         * 按服务器的表单大小和参数数量限制初始化表单缓存。
         *
         * @param request 待缓存的表单请求
         * @param config 服务器连接器配置
         */
        FormInput(HttpServletRequest request, ServerProperties.Tomcat config) {
            super(request, Math.toIntExact(config.getMaxHttpFormPostSize().toBytes()));
            parameterLimit = config.getMaxParameterCount();
        }

        /**
         * 在表单正文超过缓存上限时终止解析。
         *
         * @param limit 正文大小上限，单位为字节
         */
        @Override
        protected void handleContentOverflow(int limit) {
            throw new IllegalStateException("表单超过容器大小限制");
        }

        /**
         * 首次访问时合并查询串和表单参数，并缓存解析结果或失败原因。
         *
         * @return 参数名到同名参数值数组的映射
         */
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

        /**
         * 读取原始表单正文并按 Tomcat 规则解析查询串与请求体。
         *
         * @return 合并后的表单参数
         */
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

        /**
         * 读取指定参数的第一个值。
         *
         * @param key 参数名
         * @return 首个参数值，参数不存在时为 null
         */
        @Override
        public String getParameter(String key) {
            String[] values = getParameterValues(key);
            return values == null || values.length == 0 ? null : values[0];
        }

        /**
         * 查询同名参数的全部取值。
         *
         * @param key 参数名
         * @return 参数值数组，参数不存在时为 null
         */
        @Override
        public String[] getParameterValues(String key) {
            return getParameterMap().get(key);
        }

        /**
         * 枚举已解析的查询串和表单参数名称。
         *
         * @return 不重复的参数名
         */
        @Override
        public Enumeration<String> getParameterNames() {
            return Collections.enumeration(getParameterMap().keySet());
        }
    }

    /** 数据直接写回原响应。只旁路复制文本，二进制与长连接只计量，避免缓存整个文件。 */
    private static final class Capture extends HttpServletResponseWrapper {
        /** 包含操作日志标记的原始请求。 */
        private final HttpServletRequest request;
        /** 通过字节流输出的文本副本。 */
        private ByteArrayOutputStream text;
        /** 通过字符输出器写入的文本副本。 */
        private StringWriter characters;
        /** 统计响应字节并按需复制正文的输出流。 */
        private ServletOutputStream stream;
        /** 同时写入原响应和文本副本的字符输出器。 */
        private PrintWriter writer;
        /** 通过字节流实际写出的字节数。 */
        private long bytes;
        /** 请求处理或异步执行期间捕获的异常。 */
        private Throwable failure;

        /**
         * 绑定原始响应和用于判断是否记录日志的请求。
         *
         * @param request 当前请求
         * @param response 待包装的 HTTP 响应
         */
        private Capture(HttpServletRequest request, HttpServletResponse response) {
            super(response);
            this.request = request;
        }

        /**
         * 检查本次请求是否已登记操作日志。
         *
         * @return 已登记时为 true
         */
        private boolean recording() {
            return request.getAttribute(LogAspect.REQUEST_LOG) != null;
        }

        /**
         * 根据媒体类型及下载响应头判断能否保留响应文本。
         *
         * @return 允许复制文本正文时为 true
         */
        private boolean textResponse() {
            return LogAspect.isText(getContentType()) && StrUtil.isBlank(getHeader("Content-Disposition"));
        }

        /**
         * 为需要记录正文的文本响应保留字符副本，其余响应沿用原输出器。
         *
         * @return 用于写入响应正文的字符输出器
         * @throws IOException 无法获取原始响应的字符输出器时
         */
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

        /**
         * 包装原始输出流，统计写入字节数并按需复制文本。
         *
         * @return 写入客户端响应的字节流
         * @throws IOException 无法获取原始响应的字节输出流时
         */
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
                /**
                 * 向客户端写入一个字节并按需复制到日志缓冲区。
                 *
                 * @param value 待写入的字节
                 * @throws IOException 写入原始响应输出流失败时
                 */
                @Override
                public void write(int value) throws IOException {
                    target.write(value);
                    if (copyText()) {
                        text.write(value);
                    }
                    bytes++;
                }

                /**
                 * 写入指定字节区间并累计响应大小。
                 *
                 * @param data 源字节数组
                 * @param off 起始下标
                 * @param len 写入的字节数
                 * @throws IOException 写入原始响应输出流失败时
                 */
                @Override
                public void write(byte[] data, int off, int len) throws IOException {
                    target.write(data, off, len);
                    if (copyText()) {
                        text.write(data, off, len);
                    }
                    bytes += len;
                }

                /**
                 * 首次写入时判断是否需要为操作日志复制文本。
                 *
                 * @return 应保留文本副本时为 true
                 */
                private boolean copyText() {
                    if (bytes == 0 && text == null && textResponse()) {
                        text = new ByteArrayOutputStream();
                    }
                    return text != null;
                }

                /**
                 * 查询原始响应流是否可继续非阻塞写入。
                 *
                 * @return 可立即写入时为 true
                 */
                @Override
                public boolean isReady() { return target.isReady(); }

                /**
                 * 向原始响应流注册异步写入监听器。
                 *
                 * @param listener 接收可写和失败事件的监听器
                 */
                @Override
                public void setWriteListener(WriteListener listener) { target.setWriteListener(listener); }

                /**
                 * 将已缓冲的响应数据刷新到原始输出流。
                 *
                 * @throws IOException 刷新原始响应输出流失败时
                 */
                @Override
                public void flush() throws IOException { target.flush(); }

                /**
                 * 关闭所包装的响应输出流。
                 *
                 * @throws IOException 关闭原始响应输出流失败时
                 */
                @Override
                public void close() throws IOException { target.close(); }
            };
            return stream;
        }

        /** 清空原始响应缓冲区和已采集的正文副本。 */
        @Override
        public void resetBuffer() {
            super.resetBuffer();
            clearCopy();
        }

        /** 重置原始响应并释放当前输出器和正文副本。 */
        @Override
        public void reset() {
            super.reset();
            clearCopy();
            writer = null;
            stream = null;
            characters = null;
        }

        /** 清空已保存的字符、字节以及响应大小计数。 */
        private void clearCopy() {
            bytes = 0;
            text = null;
            if (characters != null) {
                characters.getBuffer().setLength(0);
            }
        }

        /**
         * 按响应字符集还原文本，二进制响应仅提取文件摘要。
         *
         * @param logs 用于生成文件描述的日志切面
         * @return 可记录的响应正文或文件摘要，无可记录内容时为 null
         */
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
