package com.ruoyi.common.utils;

import lombok.extern.log4j.Log4j2;

/**
 * 处理并记录日志文件
 *
 * @author ruoyi
 */
@Log4j2(topic = "sys-user")
public class LogUtils {
    public static void logLogin(String message, Object... args) {
        log.info(message, args);
    }

    public static String getBlock(Object msg) {
        if (msg == null) {
            msg = "";
        }
        return "[" + msg.toString() + "]";
    }
}
