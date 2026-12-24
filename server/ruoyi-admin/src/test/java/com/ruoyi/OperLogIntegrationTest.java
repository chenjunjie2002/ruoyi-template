package com.ruoyi;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.framework.aspectj.LogAspect;
import com.ruoyi.framework.security.context.PermissionContextHolder;
import com.ruoyi.system.mapper.SysChangeLogMapper;
import com.ruoyi.system.mapper.SysFileResourceMapper;
import com.ruoyi.system.service.ISysOperLogService;
import feign.FeignException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.awaitility.Awaitility.await;

/** 仅在显式指定的隔离库执行。测试用入口和客户端不进入应用包。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_OPER_LOG_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = {RuoYiApplication.class, OperLogIntegrationTest.TestConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.address=127.0.0.1")
class OperLogIntegrationTest {
    private static final String PATH = "/oper-log-test";
    private static final String BODY = "调用原文 测试&?=🎯";

    @TestConfiguration
    @EnableFeignClients(clients = Probe.class)
    @Import({ProbeController.class, Branch.class})
    static class TestConfig {
    }

    @FeignClient(name = "operlog-probe", url = "http://127.0.0.1")
    interface Probe {
        @GetMapping(PATH + "/start")
        ResponseEntity<R<String>> start(URI target);

        @Log(title = "顺序调用")
        @PostMapping(value = PATH + "/call/{name}", consumes = MediaType.TEXT_PLAIN_VALUE)
        R<String> invoke(URI target, @PathVariable("name") String name, @RequestParam("page") int page,
                         @RequestHeader("X-Probe") String label, @RequestBody String text);

        @Log(title = "保留调用", clearable = false)
        @GetMapping(PATH + "/protected")
        R<String> retain(URI target);

        @Log(title = "异常调用")
        @GetMapping(PATH + "/failure")
        R<String> failure(URI target);

        @Log(title = "并行调用")
        @GetMapping(PATH + "/branch/{name}")
        R<String> parallel(URI target, @PathVariable("name") String name);
    }

    @TestComponent
    static class Branch {
        @Autowired
        private Probe probe;

        @Async
        public CompletableFuture<String> run(URI target, String name) {
            assertThat(Thread.currentThread().isVirtual()).isTrue();
            assertThat(RequestContextHolder.getRequestAttributes()).isNull();
            assertThat(PermissionContextHolder.getContext()).isEqualTo("test:branch");
            assertThat(MDC.get(OperLogConstants.TRACE_ID)).isEqualTo(LogAspect.currentCall().traceId());
            return CompletableFuture.completedFuture(probe.parallel(target, name).getData());
        }
    }

    @TestComponent
    @Anonymous
    @RestController
    static class ProbeController {
        @Autowired
        private Probe probe;
        @Autowired
        private Branch branch;

        private final CyclicBarrier barrier = new CyclicBarrier(2);

        @Log(title = "调用入口")
        @GetMapping(PATH + "/start")
        public R<String> start(HttpServletRequest request) {
            URI target = URI.create("http://127.0.0.1:" + request.getLocalPort());
            String trace = LogAspect.currentCall().traceId();
            assertThat(probe.invoke(target, "A", 3, "test", BODY).getData()).isEqualTo(trace);
            assertThat(probe.retain(target).getCode()).isEqualTo(R.FAIL);
            PermissionContextHolder.setContext("test:branch");
            CompletableFuture<String> c = branch.run(target, "C");
            CompletableFuture<String> d = branch.run(target, "D");
            assertThat(List.of(c.join(), d.join())).containsExactly(trace, trace);
            return R.ok(trace);
        }

        @PostMapping(PATH + "/call/{name}")
        public ResponseEntity<R<String>> call(@RequestHeader(OperLogConstants.TRACE_HEADER) String trace,
                                              @RequestBody String body) {
            assertThat(body).isEqualTo(BODY);
            return ResponseEntity.ok().header("X-Probe-Result", "recorded").body(R.ok(trace));
        }

        @GetMapping(PATH + "/protected")
        public R<String> retain() {
            return R.no("业务失败");
        }

        @GetMapping(PATH + "/failure")
        public ResponseEntity<R<String>> failure(@RequestHeader(OperLogConstants.TRACE_HEADER) String trace) {
            return ResponseEntity.status(503).header("X-Probe-Trace", trace).body(R.no("下游失败"));
        }

        @GetMapping(PATH + "/branch/{name}")
        public R<String> parallel(@RequestHeader(OperLogConstants.TRACE_HEADER) String trace) throws Exception {
            barrier.await(8, TimeUnit.SECONDS);
            return R.ok(trace);
        }
    }

    @Autowired
    private Probe probe;
    @Autowired
    private ISysOperLogService logs;
    @LocalServerPort
    private int port;

    @Test
    @Transactional(rollbackFor = Exception.class)
    void bindsStringKeysAndGeneratedFieldConstants(@Autowired SysChangeLogMapper changes,
                                                    @Autowired SysFileResourceMapper files) {
        String id = "9007199254740993";
        assertThat(changes.selectAffectedDeptIds(id, id)).isNotNull();
        assertThat(changes.selectDictCodes("sys_normal_disable")).isNotEmpty().allMatch(String.class::isInstance);
        assertThat(changes.selectViewerRoles(UserConstants.ADMIN_USER_ID)).isNotEmpty();
        assertThat(changes.selectViewerPermissions(List.of(UserConstants.ADMIN_ROLE_ID), UserConstants.NORMAL)).isNotNull();
        assertThat(changes.selectAuditObjects(ChangeLogConstants.USER, List.of(UserConstants.ADMIN_USER_ID)))
                .isNotEmpty();
        var query = new SysChangeLogQueryDto().setObjectType(ChangeLogConstants.USER).setObjectId(id);
        assertThat(changes.selectChanges(query, List.of(ChangeLogConstants.USER), List.of(id),
                "", "", "", true)).isNotNull();
        assertThat(files.lockObjects("probe", List.of(id))).isNotNull();
        assertThat(files.lockOwnedFiles(List.of(id), new FileAccessPojo().setUserId(id))).isNotNull();
    }

    @Test
    void preservesFeignErrorResponseAndCleansUpStandaloneCall() {
        String previous = MDC.get(OperLogConstants.TRACE_ID);
        FeignException error = assertThrows(FeignException.class,
                () -> probe.failure(URI.create("http://127.0.0.1:" + port)));
        assertThat(error.status()).isEqualTo(503);
        assertThat(error.contentUTF8()).contains("下游失败");
        assertThat(LogAspect.currentCall()).isNull();
        assertThat(MDC.get(OperLogConstants.TRACE_ID)).isEqualTo(previous);
        String trace = error.responseHeaders().entrySet().stream()
                .filter(header -> "X-Probe-Trace".equalsIgnoreCase(header.getKey()))
                .flatMap(header -> header.getValue().stream()).findFirst().orElseThrow();
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(logs.selectTrace(trace)).hasSize(1));
        SysOperLog entry = logs.selectOperLogById(logs.selectTrace(trace).getFirst().getOperId());
        assertThat(entry.getHttpStatus()).isEqualTo(503);
        assertThat(entry.getStatus()).isEqualTo(1);
        assertThat(entry.getJsonResult()).isEqualTo(error.contentUTF8());
        assertThat(entry.getErrorMsg()).isNotBlank();
    }

    @Test
    void capturesOnlyAnnotatedMethodsAndKeepsBranchOrder() {
        ResponseEntity<R<String>> response = probe.start(URI.create("http://127.0.0.1:" + port));
        String trace = response.getHeaders().getFirst(OperLogConstants.TRACE_HEADER);
        assertThat(trace).isNotBlank();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).as(response.getBody().getMsg()).isEqualTo(R.SUCCESS);
        assertThat(response.getBody().getData()).isEqualTo(trace);
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(logs.selectTrace(trace)).hasSize(5));
        Map<String, List<SysOperLog>> nodes = logs.selectTrace(trace).stream()
                .collect(Collectors.groupingBy(SysOperLog::getTitle));
        SysOperLog root = nodes.get("调用入口").getFirst();
        SysOperLog a = logs.selectOperLogById(nodes.get("顺序调用").getFirst().getOperId());
        SysOperLog b = logs.selectOperLogById(nodes.get("保留调用").getFirst().getOperId());
        assertThat(root.getLogSource()).isEqualTo(OperLogConstants.CONTROLLER);
        assertThat(root.getPreviousOperId()).isNull();
        assertThat(root.getClearable()).isTrue();
        assertThat(a.getLogSource()).isEqualTo(OperLogConstants.FEIGN);
        assertThat(a.getPreviousOperId()).isEqualTo(root.getOperId());
        assertThat(a.getRequestBody()).isEqualTo(BODY);
        assertThat(a.getRequestHeaders()).contains("X-Probe", trace);
        assertThat(a.getOperParam()).contains("name", "A", "page", "3");
        assertThat(a.getResponseHeaders()).contains("recorded");
        assertThat(a.getJsonResult()).contains(trace);
        assertThat(a.getHttpStatus()).isEqualTo(200);
        assertThat(a.getBusinessCode()).isEqualTo(R.SUCCESS);
        assertThat(b.getPreviousOperId()).isEqualTo(a.getOperId());
        assertThat(b.getClearable()).isFalse();
        assertThat(b.getStatus()).isEqualTo(1);
        assertThat(b.getBusinessCode()).isEqualTo(R.FAIL);
        assertThat(b.getErrorMsg()).isEqualTo("业务失败");
        assertThat(nodes.get("并行调用")).hasSize(2).allSatisfy(node -> {
            assertThat(node.getPreviousOperId()).isEqualTo(b.getOperId());
            assertThat(node.getParentOperId()).isEqualTo(root.getOperId());
            assertThat(node.getStatus()).isZero();
        });
        b.setClearable(true);
        logs.insertOperlog(b);
        assertThat(logs.deleteOperLogByIds(new String[]{b.getOperId()})).isZero();
        assertThat(logs.selectTrace(trace)).hasSize(5);
        assertThat(logs.selectOperLogById(b.getOperId()).getClearable()).isFalse();
    }
}
