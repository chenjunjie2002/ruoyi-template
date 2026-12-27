package com.ruoyi.common.utils;

import lombok.extern.log4j.Log4j2;

/**
 * 处理并记录日志文件
 *
 * @author ruoyi
 */
@Log4j2(topic = "sys-user")
public class LogUtils {
    /**
     * 按日志模板和参数记录登录事件。
     *
     * @param message 登录日志模板
     * @param args 按占位符顺序传入的参数
     */
    public static void logLogin(String message, Object... args) {
        log.info(message, args);
    }

    /**
     * 将一项登录日志内容包在方括号中。
     *
     * @param msg 字段值，null 按空字符串处理
     * @return 带方括号的日志片段
     */
    public static String getBlock(Object msg) {
        if (msg == null) {
            msg = "";
        }
        return "[" + msg.toString() + "]";
    }
}
