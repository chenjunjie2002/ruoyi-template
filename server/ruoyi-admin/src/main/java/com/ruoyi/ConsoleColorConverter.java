package com.ruoyi;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.slf4j.Marker;
import org.springframework.boot.ansi.AnsiColor;
import org.springframework.boot.ansi.AnsiOutput;
import org.springframework.boot.logging.logback.ColorConverter;

import java.util.List;

import static com.ruoyi.common.constant.OperLogConstants.*;

/** 控制台从 INFO 开始整条着色，较低级别沿用原有的分字段配色。 */
public class ConsoleColorConverter extends ColorConverter {

    /**
     * 在整条日志与单个字段之间选择一层着色，避免内层复位码中断正文颜色。
     *
     * @param event 控制台日志事件
     * @param in 待渲染文本
     * @return 带控制台颜色的文本或原文
     */
    @Override
    protected String transform(ILoggingEvent event, String in) {
        if (AnsiOutput.getEnabled() == AnsiOutput.Enabled.NEVER) {
            return in;
        }
        boolean wholeLine = event.getLevel().isGreaterOrEqual(Level.INFO);
        if (wholeLine != "line".equals(getFirstOption())) {
            return in;
        }
        if (wholeLine) {
            // 将复位码放在末尾换行之前，避免下一条日志以控制字符开头。
            String newline = System.lineSeparator();
            if (in.endsWith(newline)) {
                return colorLine(event, in.substring(0, in.length() - newline.length())) + newline;
            }
            return colorLine(event, in);
        }
        if ("level".equals(getFirstOption()) && event.getLevel().equals(Level.DEBUG)) {
            return toAnsiString(in, AnsiColor.BRIGHT_BLACK);
        }
        return super.transform(event, in);
    }

    /**
     * 优先沿用 Feign 摘要的配色，其余日志按 Spring Boot 的级别配色输出。
     *
     * @param event 控制台日志事件
     * @param text 包含正文和可选异常堆栈的完整日志
     * @return 着色后的日志或未启用颜色时的原文
     */
    private String colorLine(ILoggingEvent event, String text) {
        List<Marker> markers = event.getMarkerList();
        if (markers == null || markers.isEmpty()) {
            return super.transform(event, text);
        }
        return switch (markers.getFirst().getName()) {
            case FEIGN_REQUEST -> toAnsiString(text, AnsiColor.CYAN);
            case FEIGN_SUCCESS -> toAnsiString(text, AnsiColor.GREEN);
            case FEIGN_FAILURE -> toAnsiString(text, AnsiColor.RED);
            default -> super.transform(event, text);
        };
    }
}
