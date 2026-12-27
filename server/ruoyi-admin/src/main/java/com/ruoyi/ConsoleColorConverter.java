package com.ruoyi;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.slf4j.Marker;
import org.springframework.boot.ansi.AnsiColor;
import org.springframework.boot.logging.logback.ColorConverter;

import java.util.List;

import static com.ruoyi.common.constant.OperLogConstants.*;

/** 只用于控制台。消息按 Feign 标记着色，其余消息保留原样。 */
public class ConsoleColorConverter extends ColorConverter {

    /**
     * 根据 Feign 请求状态为消息着色，其他区域单独处理调试级别。
     *
     * @param event 控制台日志事件
     * @param in 待渲染文本
     * @return 带控制台颜色的文本或原文
     */
    @Override
    protected String transform(ILoggingEvent event, String in) {
        if ("message".equals(getFirstOption())) {
            List<Marker> markers = event.getMarkerList();
            if (markers == null || markers.isEmpty()) {
                return in;
            }
            return switch (markers.getFirst().getName()) {
                case FEIGN_REQUEST -> toAnsiString(in, AnsiColor.CYAN);
                case FEIGN_SUCCESS -> toAnsiString(in, AnsiColor.GREEN);
                case FEIGN_FAILURE -> toAnsiString(in, AnsiColor.RED);
                default -> in;
            };
        }
        if (event.getLevel().equals(Level.DEBUG)) {
            return toAnsiString(in, AnsiColor.BRIGHT_BLACK);
        }
        return super.transform(event, in);
    }
}
