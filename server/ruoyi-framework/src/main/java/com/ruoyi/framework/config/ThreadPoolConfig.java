package com.ruoyi.framework.config;

import cn.hutool.core.util.ObjectUtil;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.Threads;
import com.ruoyi.framework.aspectj.LogAspect;
import com.ruoyi.framework.datasource.DynamicDataSourceContextHolder;
import com.ruoyi.framework.security.context.PermissionContextHolder;
import org.apache.commons.lang3.concurrent.BasicThreadFactory;
import org.apache.skywalking.apm.toolkit.trace.RunnableWrapper;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.i18n.SimpleTimeZoneAwareLocaleContext;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 线程池配置
 *
 * @author ruoyi
 **/
@Configuration
@EnableAsync
public class ThreadPoolConfig {
    // 原始执行器只供已封装好的日志快照等基础设施使用，避免继承业务事务和数据源。
    @Bean(destroyMethod = "close")
    public ExecutorService virtualThreadPool() {
        return Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("ruoyi-vt-", 1)
                .inheritInheritableThreadLocals(false).factory());
    }

    @Bean(name = {"virtualThreadExecutor", "taskExecutor", "applicationTaskExecutor"})
    @Primary
    public AsyncTaskExecutor virtualThreadExecutor(@Qualifier("virtualThreadPool") ExecutorService pool) {
        TaskExecutorAdapter executor = new TaskExecutorAdapter(pool);
        executor.setTaskDecorator(this::decorate);
        return executor;
    }

    private Runnable decorate(Runnable task) {
        LogAspect.CallContext branch = LogAspect.currentCall();
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        String permission = PermissionContextHolder.getContext();
        String source = DynamicDataSourceContextHolder.getDataSourceType();
        // MVC 的 LocaleContext 可能延迟读取 Servlet 请求，只提取当前值。
        LocaleContext locale = new SimpleTimeZoneAwareLocaleContext(
                LocaleContextHolder.getLocale(), LocaleContextHolder.getTimeZone());
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        SecurityContext security = SecurityContextHolder.createEmptyContext();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof LoginUser user) {
            // 登录用户内的角色、权限集合可变，兄弟任务不能共享同一份对象。
            LoginUser snapshot = ObjectUtil.cloneByStream(user);
            security.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                    snapshot, null, auth.getAuthorities()));
        }
        return RunnableWrapper.of(() -> {
            // 原普通线程池存在 CallerRunsPolicy，清理时必须恢复调用线程原有的值。
            SecurityContext oldSecurity = SecurityContextHolder.getContext();
            Map<String, String> oldMdc = MDC.getCopyOfContextMap();
            LocaleContext oldLocale = LocaleContextHolder.getLocaleContext();
            String oldSource = DynamicDataSourceContextHolder.getDataSourceType();
            String oldPermission = PermissionContextHolder.getContext();
            LogAspect.CallContext previous = LogAspect.currentCall();
            try {
                SecurityContextHolder.setContext(security);
                restoreMdc(mdc);
                LocaleContextHolder.setLocaleContext(locale);
                restoreSource(source);
                PermissionContextHolder.setContext(permission);
                LogAspect.setCall(branch);
                task.run();
            } finally {
                LogAspect.setCall(previous);
                PermissionContextHolder.setContext(oldPermission);
                restoreSource(oldSource);
                LocaleContextHolder.setLocaleContext(oldLocale);
                restoreMdc(oldMdc);
                SecurityContextHolder.clearContext();
                if (oldSecurity.getAuthentication() != null) {
                    SecurityContextHolder.setContext(oldSecurity);
                }
            }
        });
    }

    private static void restoreMdc(Map<String, String> context) {
        if (context == null) {
            MDC.clear();
        } else {
            MDC.setContextMap(context);
        }
    }

    private static void restoreSource(String source) {
        if (source == null) {
            DynamicDataSourceContextHolder.clearDataSourceType();
        } else {
            DynamicDataSourceContextHolder.setDataSourceType(source);
        }
    }

    // 核心线程池大小
    private int corePoolSize = 50;

    // 最大可创建的线程数
    private int maxPoolSize = 200;

    // 队列最大长度
    private int queueCapacity = 1000;

    // 线程池维护线程所允许的空闲时间
    private int keepAliveSeconds = 300;

    @Bean(name = "threadPoolTaskExecutor")
    public ThreadPoolTaskExecutor threadPoolTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setMaxPoolSize(maxPoolSize);
        executor.setTaskDecorator(this::decorate);
        executor.setCorePoolSize(corePoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setKeepAliveSeconds(keepAliveSeconds);
        // 线程池对拒绝任务(无线程可用)的处理策略
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }

    /**
     * 执行周期性或定时任务
     */
    @Bean(name = "scheduledExecutorService")
    protected ScheduledExecutorService scheduledExecutorService() {
        return new ScheduledThreadPoolExecutor(corePoolSize,
                new BasicThreadFactory.Builder().namingPattern("schedule-pool-%d").daemon(true).build(),
                new ThreadPoolExecutor.CallerRunsPolicy()) {
            @Override
            protected void afterExecute(Runnable r, Throwable t) {
                super.afterExecute(r, t);
                Threads.printException(r, t);
            }
        };
    }
}
