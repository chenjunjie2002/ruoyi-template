package com.ruoyi;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.OutputStreamAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MarkerFactory;
import org.springframework.boot.ansi.AnsiColor;
import org.springframework.boot.ansi.AnsiOutput;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.ruoyi.common.constant.OperLogConstants.*;
import static org.assertj.core.api.Assertions.assertThat;

/** 使用项目的 Logback 编码器对比控制台与文件输出。 */
class ConsoleColorConverterTest {
    private final AnsiOutput.Enabled previous = AnsiOutput.getEnabled();
    private final Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);

    /** 恢复 Spring Boot 的全局颜色开关。 */
    @AfterEach
    void restoreAnsi() {
        AnsiOutput.setEnabled(previous);
    }

    /** 校验整条日志只着色一次，正文与异常堆栈均在复位码之前。 */
    @Test
    void colorsEntireEventAndKeepsFilesPlain() {
        AnsiOutput.setEnabled(AnsiOutput.Enabled.ALWAYS);
        assertColor(Level.INFO, null, AnsiColor.GREEN);
        assertColor(Level.WARN, null, AnsiColor.YELLOW);
        assertColor(Level.ERROR, null, AnsiColor.RED);
        assertColor(Level.INFO, FEIGN_REQUEST, AnsiColor.CYAN);
        assertColor(Level.INFO, FEIGN_SUCCESS, AnsiColor.GREEN);
        assertColor(Level.WARN, FEIGN_FAILURE, AnsiColor.RED);
    }

    /** DEBUG 保留灰色级别标识与原色正文，关闭颜色后各级别都与文件格式一致。 */
    @Test
    void preservesDebugStyleAndDisablesAllColors() {
        AnsiOutput.setEnabled(AnsiOutput.Enabled.ALWAYS);
        LoggingEvent debug = new LoggingEvent(null, root, Level.DEBUG, "调试正文", null, null);
        assertThat(encode("console", debug))
                .contains(AnsiOutput.toString(AnsiColor.BRIGHT_BLACK, "DEBUG"))
                .contains(AnsiOutput.toString(AnsiColor.CYAN, root.getName()))
                .endsWith(" 调试正文" + System.lineSeparator());

        AnsiOutput.setEnabled(AnsiOutput.Enabled.NEVER);
        for (Level level : List.of(Level.TRACE, Level.DEBUG, Level.INFO, Level.WARN, Level.ERROR)) {
            LoggingEvent event = new LoggingEvent(null, root, level, "纯文本", null, null);
            event.addMarker(MarkerFactory.getMarker(FEIGN_FAILURE));
            assertThat(encode("console", event)).doesNotContain("\033").isEqualTo(encode("file_info", event));
        }
    }

    /**
     * 以文件格式作为纯文本基准，对比同一事件的控制台颜色和换行位置。
     *
     * @param level 日志级别
     * @param marker 可选的 Feign 标记
     * @param color 预期整条日志的颜色
     */
    private void assertColor(Level level, String marker, AnsiColor color) {
        Throwable cause = level == Level.ERROR ? new IllegalStateException("测试异常") : null;
        LoggingEvent event = new LoggingEvent(null, root, level, "正文 {}", cause, new String[]{"参数"});
        if (marker != null) {
            event.addMarker(MarkerFactory.getMarker(marker));
        }
        String plain = encode(level == Level.ERROR ? "file_error" : "file_info", event);
        String newline = System.lineSeparator();
        assertThat(plain).contains("正文 参数").doesNotContain("\033").endsWith(newline);
        if (cause != null) {
            assertThat(plain).containsOnlyOnce("测试异常");
        }
        String text = plain.substring(0, plain.length() - newline.length());
        assertThat(encode("console", event)).isEqualTo(AnsiOutput.toString(color, text) + newline);
    }

    /**
     * 直接调用指定输出目标的编码器，不投递测试日志。
     *
     * @param name 根日志记录器的输出目标名称
     * @param event 待编码的日志事件
     * @return 日志编码后的文本
     */
    private String encode(String name, LoggingEvent event) {
        OutputStreamAppender<ILoggingEvent> appender = (OutputStreamAppender<ILoggingEvent>) root.getAppender(name);
        return new String(appender.getEncoder().encode(event), StandardCharsets.UTF_8);
    }
}
