package com.ruoyi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.dto.SysHolidaySyncDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.OperatorType;
import com.ruoyi.framework.aspectj.LogAspect;
import com.ruoyi.framework.config.ThreadPoolConfig;
import com.ruoyi.framework.datasource.DynamicDataSourceContextHolder;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import com.ruoyi.framework.security.context.PermissionContextHolder;
import com.ruoyi.framework.security.filter.OperLogFilter;
import com.ruoyi.system.feign.HolidayFeign;
import com.ruoyi.web.controller.business.SysHolidayController;
import com.xxl.job.core.context.XxlJobContext;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import feign.Feign;
import feign.Request;
import feign.Response;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.cloud.openfeign.support.SpringMvcContract;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.method.HandlerMethod;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OperLogContextTest {
    @AfterEach
    void clear() {
        XxlJobContext.setXxlJobContext(null);
        SecurityContextHolder.clearContext();
        PermissionContextHolder.setContext(null);
        LogAspect.setCall(null);
        DynamicDataSourceContextHolder.clearDataSourceType();
        LocaleContextHolder.resetLocaleContext();
        MDC.clear();
    }

    static class ScheduledProbe {
        @XxlJob("testJob")
        public void execute(Runnable action) {
            action.run();
        }
    }

    @Test
    void linksScheduledFeignCallsAndRestoresTheExecutorThread() throws Exception {
        ArrayList<SysOperLog> records = new ArrayList<SysOperLog>();
        AsyncFactory delivery = new AsyncFactory(null, null, null, null) {
            @Override
            public void recordOper(SysOperLog entry) {
                records.add(entry);
            }
        };
        LogAspect aspect = new LogAspect(delivery, new ObjectMapper(), null);
        AspectJProxyFactory proxy = new AspectJProxyFactory(new ScheduledProbe());
        proxy.addAspect(aspect);
        ScheduledProbe task = proxy.getProxy();
        HolidayFeign client = Feign.builder().contract(new SpringMvcContract()).addCapability(aspect)
                .client((Request request, Request.Options options) -> Response.builder().request(request).status(204).build())
                .target(HolidayFeign.class, "http://localhost");
        LogAspect.CallContext outer = new LogAspect.CallContext("old", "parent", "previous", null, "admin", null, false);
        LogAspect.setCall(outer);
        MDC.put(OperLogConstants.TRACE_ID, outer.traceId());
        XxlJobContext.setXxlJobContext(new XxlJobContext(4, "test", 99, 0, null, 0, 1));
        task.execute(() -> {
            client.getYear(2026);
            client.getYear(2027);
        });
        assertThat(records).hasSize(3);
        SysOperLog root = records.getLast();
        assertThat(root.getLogSource()).isEqualTo(OperLogConstants.XXL_JOB);
        assertThat(root.getTraceId()).isNotBlank().isNotEqualTo(outer.traceId());
        assertThat(root.getParentSysOperLogId()).isNull();
        assertThat(root.getPreviousSysOperLogId()).isNull();
        assertThat(root.getOperParam()).contains("testJob", "99", "test");
        assertThat(root.getStatus()).isZero();
        assertThat(root.getHttpStatus()).isNull();
        assertThat(records).allSatisfy((SysOperLog item) -> {
            assertThat(item.getTraceId()).isEqualTo(root.getTraceId());
            assertThat(item.getOperName()).isEqualTo(OperLogConstants.JOB_OPERATOR);
            assertThat(item.getOperatorType()).isEqualTo(OperatorType.JOB.getValue());
            assertThat(item.getClearable()).isTrue();
        });
        assertThat(records.subList(0, 2)).allSatisfy((SysOperLog item) -> {
            assertThat(item.getLogSource()).isEqualTo(OperLogConstants.FEIGN);
            assertThat(item.getParentSysOperLogId()).isEqualTo(root.getId());
            assertThat(item.getRequestHeaders()).contains(root.getTraceId());
        });
        assertThat(records.getFirst().getPreviousSysOperLogId()).isEqualTo(root.getId());
        assertThat(records.getFirst().getTitle()).isEqualTo("获取2026年节假日");
        assertThat(records.get(1).getTitle()).isEqualTo("获取2027年节假日");
        assertThat(records.get(1).getPreviousSysOperLogId()).isEqualTo(records.getFirst().getId());
        assertThat(LogAspect.currentCall()).isSameAs(outer);
        assertThat(MDC.get(OperLogConstants.TRACE_ID)).isEqualTo("old");

        task.execute(() -> XxlJobHelper.handleFail("显式失败"));
        assertThat(records.getLast().getTraceId()).isNotEqualTo(root.getTraceId());
        assertThat(records.getLast().getStatus()).isOne();
        assertThat(records.getLast().getErrorMsg()).isEqualTo("显式失败");
        XxlJobContext.setXxlJobContext(new XxlJobContext(4, "", 100, 0, null, 0, 1));
        IllegalStateException error = new IllegalStateException("执行异常");
        assertThatThrownBy(() -> task.execute(() -> { throw error; })).isSameAs(error);
        assertThat(records.getLast().getStatus()).isOne();
        assertThat(records.getLast().getBusinessCode()).isEqualTo(XxlJobContext.HANDLE_CODE_FAIL);
        assertThat(records.getLast().getErrorMsg()).contains(error.getMessage());
        assertThat(LogAspect.currentCall()).isSameAs(outer);
        assertThat(MDC.get(OperLogConstants.TRACE_ID)).isEqualTo("old");
        XxlJobContext.setXxlJobContext(null);
        task.execute(() -> assertThat(LogAspect.currentCall()).isSameAs(outer));
        assertThat(records).hasSize(5);

        // 手动同步由 MVC 建立独立入口，不能沿用调度线程的操作类别。
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/system/holiday/sync");
        HandlerMethod handler = new HandlerMethod(new SysHolidayController(null), "sync", SysHolidaySyncDto.class);
        aspect.preHandle(request, new MockHttpServletResponse(), handler);
        client.getYear(2026);
        SysOperLog manual = (SysOperLog) request.getAttribute(LogAspect.REQUEST_LOG);
        assertThat(manual.getLogSource()).isEqualTo(OperLogConstants.CONTROLLER);
        assertThat(records.getLast().getParentSysOperLogId()).isEqualTo(manual.getId());
        assertThat(records.getLast().getOperatorType()).isEqualTo(OperatorType.MANAGE.getValue());
    }

    @Test
    void capturesASeparateLoginAndTraceSnapshotForEachTask() throws Exception {
        ThreadPoolConfig config = new ThreadPoolConfig();
        try (ExecutorService pool = config.virtualThreadPool()) {
            AsyncTaskExecutor executor = config.virtualThreadExecutor(pool);
            SysUser user = new SysUser();
            user.setId("9007199254740993");
            user.setUserName("original");
            LoginUser login = new LoginUser(user.getId(), "100", user, Set.of("test:read"));
            UsernamePasswordAuthenticationToken auth = UsernamePasswordAuthenticationToken.authenticated(login, null, List.of());
            SecurityContextHolder.getContext().setAuthentication(auth);
            MDC.put(OperLogConstants.TRACE_ID, "first");
            LogAspect.setCall(new LogAspect.CallContext("first", "parent", "previous", null, "original", null, false));
            DynamicDataSourceContextHolder.setDataSourceType("MASTER");
            PermissionContextHolder.setContext("test:read");
            LocaleContextHolder.setLocale(Locale.JAPAN);
            Future<?> first = executor.submit(() -> {
                assertThat(Thread.currentThread().isVirtual()).isTrue();
                assertThat(RequestContextHolder.getRequestAttributes()).isNull();
                LoginUser principal = (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                assertThat(principal).isNotSameAs(login);
                assertThat(principal.getUserId()).isEqualTo(user.getId());
                assertThat(principal.getUsername()).isEqualTo("original");
                assertThat(principal.getPermissions()).containsExactly("test:read");
                assertThat(MDC.get(OperLogConstants.TRACE_ID)).isEqualTo("first");
                assertThat(LogAspect.currentCall().previousId()).isEqualTo("previous");
                assertThat(DynamicDataSourceContextHolder.getDataSourceType()).isEqualTo("MASTER");
                assertThat(PermissionContextHolder.getContext()).isEqualTo("test:read");
                assertThat(LocaleContextHolder.getLocale()).isEqualTo(Locale.JAPAN);
                principal.getUser().setUserName("child");
                PermissionContextHolder.setContext("child");
                LogAspect.setCall(null);
            });
            MDC.put(OperLogConstants.TRACE_ID, "second");
            first.get(5, TimeUnit.SECONDS);
            assertThat(login.getUsername()).isEqualTo("original");
            assertThat(PermissionContextHolder.getContext()).isEqualTo("test:read");
            assertThat(LogAspect.currentCall().previousId()).isEqualTo("previous");
            clear();
            executor.submit(() -> {
                assertThat(LogAspect.currentCall()).isNull();
                assertThat(PermissionContextHolder.getContext()).isNull();
                assertThat(DynamicDataSourceContextHolder.getDataSourceType()).isNull();
                assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
                assertThat(MDC.get(OperLogConstants.TRACE_ID)).isNull();
            }).get(5, TimeUnit.SECONDS);
        }
    }

    @Test
    void keepsRawFormWhenParametersAreReadBeforeTheController() throws Exception {
        SysOperLog log = new SysOperLog();
        LogAspect capture = new LogAspect(null, new ObjectMapper(), null) {
            @Override
            public void finish(SysOperLog entry, Throwable error) {
                assertThat(entry).isSameAs(log);
                assertThat(error).isNull();
            }
        };
        String body = "key=a+b&key=c%20z&empty=&language=%e4%b8%ad%e6%96%87";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/form");
        request.setContentType(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addParameter("query", "one");
        OperLogFilter filter = new OperLogFilter(capture, new ServerProperties());
        filter.doFilter(request, new MockHttpServletResponse(), (ServletRequest req, ServletResponse res) -> {
            assertThat(req.getParameter("query")).isEqualTo("one");
            req.setAttribute(LogAspect.REQUEST_LOG, log);
            assertThat(req.getParameterValues("key")).containsExactly("a b", "c z");
            assertThat(req.getParameter("empty")).isEmpty();
            assertThat(req.getParameter("language")).isEqualTo("中文");
        });
        assertThat(log.getRequestBody()).isEqualTo(body);
    }

    @Test
    void doesNotStartAnotherTraceOnServletRedispatch() throws Exception {
        LogAspect aspect = new LogAspect(null, new ObjectMapper(), null);
        HandlerMethod handler = new HandlerMethod((Runnable) () -> {}, Runnable.class.getMethod("run"));
        for (DispatcherType type : List.of(DispatcherType.ASYNC, DispatcherType.ERROR)) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setDispatcherType(type);
            MockHttpServletResponse response = new MockHttpServletResponse();
            assertThat(aspect.preHandle(request, response, handler)).isTrue();
            assertThat(response.getHeader(OperLogConstants.TRACE_HEADER)).isNull();
            assertThat(LogAspect.currentCall()).isNull();
            assertThat(MDC.get(OperLogConstants.TRACE_ID)).isNull();
        }
    }

    @Test
    void rejectsLogOnProxiedServiceMethodsAtStartup() {
        class InvalidTask implements Runnable {
            @Log
            @Override
            public void run() {
            }
        }
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        beans.registerSingleton("invalidProxy", new ProxyFactory(new InvalidTask()).getProxy());
        LogAspect aspect = new LogAspect(null, new ObjectMapper(), beans);
        assertThatThrownBy(aspect::afterSingletonsInstantiated).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("InvalidTask.run");
    }

    @Test
    void rejectsLogOnServiceMethodsAtStartup() {
        class NotAController {
            @Log
            public void save() {
            }
        }
        DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
        beans.registerSingleton("invalid", new NotAController());
        LogAspect aspect = new LogAspect(null, new ObjectMapper(), beans);
        assertThatThrownBy(aspect::afterSingletonsInstantiated).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("save");
    }
}
