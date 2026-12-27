package com.ruoyi.common.filter;

import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.utils.http.HttpHelper;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;

/**
 * 构建可重复读取inputStream的request
 *
 * @author ruoyi
 */
public class RepeatedlyRequestWrapper extends HttpServletRequestWrapper {
    /** 首次读取并缓存的请求正文字节。 */
    private final byte[] body;

    /**
     * 统一请求和响应编码，并缓存请求体供后续重复读取。
     *
     * @param request 原始 HTTP 请求
     * @param response 需要设置 UTF-8 编码的响应
     * @throws IOException 读取请求正文或处理字符编码失败时
     */
    public RepeatedlyRequestWrapper(HttpServletRequest request, ServletResponse response) throws IOException {
        super(request);
        request.setCharacterEncoding(Constants.UTF8);
        response.setCharacterEncoding(Constants.UTF8);

        body = HttpHelper.getBodyString(request).getBytes(Constants.UTF8);
    }

    /**
     * 在缓存内容上创建新的字符读取器。
     *
     * @return 从请求体开头读取的字符流
     * @throws IOException 读取请求正文或处理字符编码失败时
     */
    @Override
    public BufferedReader getReader() throws IOException {
        return new BufferedReader(new InputStreamReader(getInputStream()));
    }

    /**
     * 为本次读取重新包装请求体字节。
     *
     * @return 独立的 Servlet 输入流
     * @throws IOException 读取请求正文或处理字符编码失败时
     */
    @Override
    public ServletInputStream getInputStream() throws IOException {
        final ByteArrayInputStream bais = new ByteArrayInputStream(body);
        return new ServletInputStream() {
            /**
             * 顺序读取缓冲区中的下一个字节。
             *
             * @return 无符号字节值，流末尾返回 -1
             * @throws IOException 读取请求正文或处理字符编码失败时
             */
            @Override
            public int read() throws IOException {
                return bais.read();
            }

            /**
             * 报告包装时缓存的请求体总长度。
             *
             * @return 缓存内容的字节数
             * @throws IOException 读取请求正文或处理字符编码失败时
             */
            @Override
            public int available() throws IOException {
                return body.length;
            }

            /**
             * 报告重复读取流的固定完成状态。
             *
             * @return 始终为 false
             */
            @Override
            public boolean isFinished() {
                return false;
            }

            /**
             * 报告重复读取流的固定就绪状态。
             *
             * @return 始终为 false
             */
            @Override
            public boolean isReady() {
                return false;
            }

            /**
             * 保留同步读取模式，不注册异步回调。
             *
             * @param readListener 调用方传入的读取监听器
             */
            @Override
            public void setReadListener(ReadListener readListener) {

            }
        };
    }
}
