package com.ruoyi;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.springframework.boot.ansi.AnsiColor;
import org.springframework.boot.logging.logback.ColorConverter;

public class DebugGrayColorConverter extends ColorConverter {

    @Override
    protected String transform(ILoggingEvent event, String in) {
        if (event.getLevel().equals(Level.DEBUG)) {
            return toAnsiString(in, AnsiColor.BRIGHT_BLACK);
        }
        return super.transform(event, in);
    }
}
