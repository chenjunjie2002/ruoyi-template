package com.ruoyi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

import java.util.TimeZone;

/**
 * 启动程序
 *
 * @author ruoyi
 */
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class RuoYiApplication {
    /**
     * 将默认时区设为上海时区并启动若依服务。
     *
     * @param args Spring Boot 启动参数
     */
    public static void main(String[] args) {
        // 设置 JVM 全局默认时区
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));

        // System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(RuoYiApplication.class, args);
    }
}
