package com.ruoyi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.framework.aspectj.LogAspect;
import com.ruoyi.framework.config.ThreadPoolConfig;
import com.ruoyi.framework.datasource.DynamicDataSourceContextHolder;
import com.ruoyi.framework.security.context.PermissionContextHolder;
import com.ruoyi.framework.security.filter.OperLogFilter;
import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.autoconfigure.web.ServerProperties;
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
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OperLogContextTest {
    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
        PermissionContextHolder.setContext(null);
        LogAspect.setCall(null);
        DynamicDataSourceContextHolder.clearDataSourceType();
        LocaleContextHolder.resetLocaleContext();
        MDC.clear();
    }

    @Test
    void capturesASeparateLoginAndTraceSnapshotForEachTask() throws Exception {
        ThreadPoolConfig config = new ThreadPoolConfig();
        try (var pool = config.virtualThreadPool()) {
            AsyncTaskExecutor executor = config.virtualThreadExecutor(pool);
            SysUser user = new SysUser();
            user.setUserId("9007199254740993");
            user.setUserName("original");
            LoginUser login = new LoginUser(user.getUserId(), "100", user, Set.of("test:read"));
            var auth = UsernamePasswordAuthenticationToken.authenticated(login, null, List.of());
            SecurityContextHolder.getContext().setAuthentication(auth);
            MDC.put(OperLogConstants.TRACE_ID, "first");
            LogAspect.setCall(new LogAspect.CallContext("first", "parent", "previous", null, "original", null));
            DynamicDataSourceContextHolder.setDataSourceType("MASTER");
            PermissionContextHolder.setContext("test:read");
            LocaleContextHolder.setLocale(Locale.JAPAN);
            var first = executor.submit(() -> {
                assertThat(Thread.currentThread().isVirtual()).isTrue();
                assertThat(RequestContextHolder.getRequestAttributes()).isNull();
                var principal = (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
                assertThat(principal).isNotSameAs(login);
                assertThat(principal.getUserId()).isEqualTo(user.getUserId());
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
        var log = new SysOperLog();
        var capture = new LogAspect(null, new ObjectMapper(), null) {
            @Override
            public void finish(SysOperLog entry, Throwable error) {
                assertThat(entry).isSameAs(log);
                assertThat(error).isNull();
            }
        };
        String body = "key=a+b&key=c%20z&empty=&language=%e4%b8%ad%e6%96%87";
        var request = new MockHttpServletRequest("POST", "/form");
        request.setContentType(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addParameter("query", "one");
        var filter = new OperLogFilter(capture, new ServerProperties());
        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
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
        var aspect = new LogAspect(null, new ObjectMapper(), null);
        var handler = new HandlerMethod((Runnable) () -> {}, Runnable.class.getMethod("run"));
        for (var type : List.of(DispatcherType.ASYNC, DispatcherType.ERROR)) {
            var request = new MockHttpServletRequest();
            request.setDispatcherType(type);
            var response = new MockHttpServletResponse();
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
        var beans = new DefaultListableBeanFactory();
        beans.registerSingleton("invalidProxy", new ProxyFactory(new InvalidTask()).getProxy());
        var aspect = new LogAspect(null, new ObjectMapper(), beans);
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
        var beans = new DefaultListableBeanFactory();
        beans.registerSingleton("invalid", new NotAController());
        var aspect = new LogAspect(null, new ObjectMapper(), beans);
        assertThatThrownBy(aspect::afterSingletonsInstantiated).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("save");
    }
}
