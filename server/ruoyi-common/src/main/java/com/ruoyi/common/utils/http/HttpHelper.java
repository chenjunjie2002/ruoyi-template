package com.ruoyi.common.utils.http;

import jakarta.servlet.ServletRequest;
import lombok.extern.log4j.Log4j2;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * 通用http工具封装
 *
 * @author ruoyi
 */
@Log4j2
public class HttpHelper {
    /**
     * 按 UTF-8 逐行读取请求体，结束后关闭输入流。
     *
     * @param request 待读取的请求
     * @return 不含行分隔符的正文，读取异常时保留已读取的部分
     */
    public static String getBodyString(ServletRequest request) {
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = null;
        try (InputStream inputStream = request.getInputStream()) {
            reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            String line = "";
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        } catch (IOException e) {
            log.warn("读取请求内容失败", e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    log.error("关闭请求流失败", e);
                }
            }
        }
        return sb.toString();
    }
}
