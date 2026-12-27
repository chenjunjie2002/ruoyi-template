package com.ruoyi.common.filter;

import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.html.EscapeUtil;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.apache.commons.io.IOUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * XSS过滤处理
 *
 * @author ruoyi
 */
public class XssHttpServletRequestWrapper extends HttpServletRequestWrapper {
    /**
     * 包装需要清理输入内容的 HTTP 请求。
     *
     * @param request 原始请求
     */
    public XssHttpServletRequestWrapper(HttpServletRequest request) {
        super(request);
    }

    /**
     * 清理同名参数的每个值并去掉首尾空白。
     *
     * @param name 请求参数名
     * @return 清理后的参数值数组，参数不存在时为 null
     */
    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if (values != null) {
            int length = values.length;
            String[] escapesValues = new String[length];
            for (int i = 0; i < length; i++) {
                // 防xss攻击和过滤前后空格
                escapesValues[i] = EscapeUtil.clean(values[i]).trim();
            }
            return escapesValues;
        }
        return super.getParameterValues(name);
    }

    /**
     * 清理非空 JSON 正文，其他内容沿用原始输入流。
     *
     * @return 供下游读取请求正文的输入流
     * @throws IOException 读取请求正文或处理字符编码失败时
     */
    @Override
    public ServletInputStream getInputStream() throws IOException {
        // 非json类型，直接返回
        if (!isJsonRequest()) {
            return super.getInputStream();
        }

        // 为空，直接返回
        String json = IOUtils.toString(super.getInputStream(), "utf-8");
        if (StringUtils.isEmpty(json)) {
            return super.getInputStream();
        }

        // xss过滤
        json = EscapeUtil.clean(json).trim();
        byte[] jsonBytes = json.getBytes("utf-8");
        final ByteArrayInputStream bis = new ByteArrayInputStream(jsonBytes);
        return new ServletInputStream() {
            /**
             * 报告已完成清理的内存流状态。
             *
             * @return 始终为 true
             */
            @Override
            public boolean isFinished() {
                return true;
            }

            /**
             * 报告清理后的内存流是否可直接读取。
             *
             * @return 始终为 true
             */
            @Override
            public boolean isReady() {
                return true;
            }

            /**
             * 报告包装时缓存的请求体总长度。
             *
             * @return 缓存内容的字节数
             * @throws IOException 读取请求正文或处理字符编码失败时
             */
            @Override
            public int available() throws IOException {
                return jsonBytes.length;
            }

            /**
             * 保留同步读取模式，不注册异步回调。
             *
             * @param readListener 调用方传入的读取监听器
             */
            @Override
            public void setReadListener(ReadListener readListener) {
            }

            /**
             * 顺序读取缓冲区中的下一个字节。
             *
             * @return 无符号字节值，流末尾返回 -1
             * @throws IOException 读取请求正文或处理字符编码失败时
             */
            @Override
            public int read() throws IOException {
                return bis.read();
            }
        };
    }

    /**
     * 检查 Content-Type 是否以 application/json 开头。
     *
     * @return 请求正文为 JSON 时为 true
     */
    public boolean isJsonRequest() {
        String header = super.getHeader(HttpHeaders.CONTENT_TYPE);
        return StringUtils.startsWithIgnoreCase(header, MediaType.APPLICATION_JSON_VALUE);
    }
}