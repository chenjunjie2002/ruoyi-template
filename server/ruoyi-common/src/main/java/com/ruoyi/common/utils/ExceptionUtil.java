package com.ruoyi.common.utils;

import org.apache.commons.lang3.exception.ExceptionUtils;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * 错误信息处理类。
 *
 * @author ruoyi
 */
public class ExceptionUtil {
    /**
     * 将异常堆栈及其原因链完整写入字符串。
     *
     * @param e 待记录的异常
     * @return 包含堆栈的错误详情
     */
    public static String getExceptionMessage(Throwable e) {
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw, true));
        return sw.toString();
    }

    /**
     * 沿异常原因链查找最底层的异常消息。
     *
     * @param e 待分析的异常
     * @return 根因消息，无异常时返回空字符串，无消息时返回文本 null
     */
    public static String getRootErrorMessage(Exception e) {
        Throwable root = ExceptionUtils.getRootCause(e);
        root = (root == null ? e : root);
        if (root == null) {
            return "";
        }
        String msg = root.getMessage();
        if (msg == null) {
            return "null";
        }
        return StringUtils.defaultString(msg);
    }
}
