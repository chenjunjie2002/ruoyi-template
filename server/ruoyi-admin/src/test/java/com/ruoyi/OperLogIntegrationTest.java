package com.ruoyi;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.enums.LogSource;
import com.ruoyi.framework.aspectj.LogAspect;
import com.ruoyi.framework.security.context.PermissionContextHolder;
import com.ruoyi.system.mapper.SysChangeLogMapper;
import com.ruoyi.system.mapper.SysMenuMapper;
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
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 仅在显式指定的隔离库执行。测试用入口和客户端不进入应用包。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_OPER_LOG_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = {RuoYiApplication.class, OperLogIntegrationTest.TestConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.address=127.0.0.1")
class OperLogIntegrationTest {
    /** 测试控制器和 Feign 客户端共用的路径前缀。 */
    private static final String PATH = "/oper-log-test";
    /** 含特殊符号和表情的请求原文。 */
    private static final String BODY = "调用原文 测试&?=🎯";

    /** 仅在操作日志集成测试中注册调用入口和 Feign 客户端。 */
    @TestConfiguration
    @EnableFeignClients(clients = Probe.class)
    @Import({ProbeController.class, Branch.class})
    static class TestConfig {
    }

    /**
     * 触发嵌套调用的测试请求。
     *
     * @param text 转发到下游后核对的原始文本
     */
    record StartRequest(String text) {
    }

    /** 向本地测试入口发送同步、异常及并行请求的 Feign 客户端。 */
    @FeignClient(name = "operlog-probe", url = "http://127.0.0.1")
    interface Probe {
        /**
         * 调用链路测试入口以触发嵌套调用。
         *
         * @param target 测试服务地址
         * @param request 入口请求体
         * @return 包含调用链标识的 HTTP 响应
         */
        @PostMapping(PATH + "/start")
        ResponseEntity<R<String>> start(URI target, @RequestBody StartRequest request);

        // 模拟第三方出站协议，验证 Feign 对路径、查询参数、头及原文的独立采集。
        /**
         * 发送带路径、查询参数、请求头及纯文本正文的顺序调用。
         *
         * @param target 测试服务地址
         * @param name 路径中的分支名
         * @param page 页码
         * @param label 自定义请求头值
         * @param text 请求正文
         * @return 下游回传的调用链标识
         */
        @Log(title = "顺序调用")
        @PostMapping(value = PATH + "/call/{name}", consumes = MediaType.TEXT_PLAIN_VALUE)
        R<String> invoke(URI target, @PathVariable("name") String name, @RequestParam("page") int page,
                         @RequestHeader("X-Probe") String label, @RequestBody String text);

        /**
         * 调用受保护的日志接口以验证业务失败场景。
         *
         * @param target 测试服务地址
         * @return 预设的业务失败结果
         */
        @Log(title = "保留调用", clearable = false)
        @PostMapping(PATH + "/protected")
        R<String> retain(URI target);

        /**
         * 发起预期返回服务不可用状态的下游调用。
         *
         * @param target 测试服务地址
         * @return 接口声明的响应体，错误状态由 Feign 处理
         */
        @Log(title = "异常调用")
        @PostMapping(PATH + "/failure")
        R<String> failure(URI target);

        /**
         * 向指定分支发起并行请求。
         *
         * @param target 测试服务地址
         * @param name 分支名
         * @return 下游回传的调用链标识
         */
        @Log(title = "并行调用")
        @PostMapping(PATH + "/branch/{name}")
        R<String> parallel(URI target, @PathVariable("name") String name);
    }

    /** 在独立线程中检查并转发调用链标识的测试分支。 */
    @TestComponent
    static class Branch {
        /** 调用下游测试接口的 Feign 客户端。 */
        @Autowired
        private Probe probe;

        /**
         * 在异步线程校验权限和调用链上下文并调用下游分支。
         *
         * @param target 测试服务地址
         * @param name 分支名
         * @return 完成时返回调用链标识的异步结果
         */
        @Async
        public CompletableFuture<String> run(URI target, String name) {
            assertThat(Thread.currentThread().isVirtual()).isTrue();
            assertThat(RequestContextHolder.getRequestAttributes()).isNull();
            assertThat(PermissionContextHolder.getContext()).isEqualTo("test:branch");
            assertThat(MDC.get(OperLogConstants.TRACE_ID)).isEqualTo(LogAspect.currentCall().traceId());
            return CompletableFuture.completedFuture(probe.parallel(target, name).getData());
        }
    }

    /** 模拟嵌套服务调用和多种响应状态的操作日志测试控制器。 */
    @TestComponent
    @Anonymous
    @RestController
    static class ProbeController {
        /** 调用下游测试接口的 Feign 客户端。 */
        @Autowired
        private Probe probe;
        /** 在独立线程中执行并行调用的测试服务。 */
        @Autowired
        private Branch branch;

        /** 等待两个并行请求同时到达的同步屏障。 */
        private final CyclicBarrier barrier = new CyclicBarrier(2);

        /**
         * 依次发起成功、业务失败和并行请求并核对调用链标识。
         *
         * @param input 待转发的测试正文
         * @param request 用于取得本机端口的请求
         * @return 本次测试调用链标识
         */
        @Log(title = "调用入口")
        @PostMapping(PATH + "/start")
        public R<String> start(@RequestBody StartRequest input, HttpServletRequest request) {
            URI target = URI.create("http://127.0.0.1:" + request.getLocalPort());
            String trace = LogAspect.currentCall().traceId();
            assertThat(probe.invoke(target, "A", 3, "test", input.text()).getData()).isEqualTo(trace);
            assertThat(probe.retain(target).getCode()).isEqualTo(ErrorCodeEnums.FAIL.getValue());
            PermissionContextHolder.setContext("test:branch");
            CompletableFuture<String> c = branch.run(target, "C");
            CompletableFuture<String> d = branch.run(target, "D");
            assertThat(List.of(c.join(), d.join())).containsExactly(trace, trace);
            return R.ok(trace);
        }

        /**
         * 检查转发的文本并返回可校验的响应头。
         *
         * @param trace 上游传入的调用链标识
         * @param body 转发的文本
         * @return 包含调用链标识和测试响应头的结果
         */
        @PostMapping(PATH + "/call/{name}")
        public ResponseEntity<R<String>> call(@RequestHeader(OperLogConstants.TRACE_HEADER) String trace,
                                              @RequestBody String body) {
            assertThat(body).isEqualTo(BODY);
            return ResponseEntity.ok().header("X-Probe-Result", "recorded").body(R.ok(trace));
        }

        /**
         * 模拟业务失败以验证不可清理日志的记录。
         *
         * @return 预设的业务失败结果
         */
        @PostMapping(PATH + "/protected")
        public R<String> retain() {
            return R.no("业务失败");
        }

        /**
         * 模拟下游服务异常并在响应头中回传调用链标识。
         *
         * @param trace 上游传入的调用链标识
         * @return 包含业务错误信息的服务不可用响应
         */
        @PostMapping(PATH + "/failure")
        public ResponseEntity<R<String>> failure(@RequestHeader(OperLogConstants.TRACE_HEADER) String trace) {
            return ResponseEntity.status(503).header("X-Probe-Trace", trace).body(R.no("下游失败"));
        }

        /**
         * 等待并发分支会合后回传上游调用链标识。
         *
         * @param trace 上游传入的调用链标识
         * @return 分支收到的调用链标识
         * @throws Exception 等待并发分支超时、被中断或同步屏障失效时
         */
        @PostMapping(PATH + "/branch/{name}")
        public R<String> parallel(@RequestHeader(OperLogConstants.TRACE_HEADER) String trace) throws Exception {
            barrier.await(8, TimeUnit.SECONDS);
            return R.ok(trace);
        }
    }

    /** 向本地测试服务发送请求的 Feign 客户端。 */
    @Autowired
    private Probe probe;
    /** 查询已落库操作记录的日志服务。 */
    @Autowired
    private ISysOperLogService logs;
    /** 测试服务随机分配的本地端口。 */
    @LocalServerPort
    private int port;

    /**
     * 验证查询可绑定字符串主键和生成的实体字段常量。
     *
     * @param changes 变更日志查询映射器
     * @param menus 菜单查询映射器
     * @param files 文件查询映射器
     */
    @Test
    @Transactional(rollbackFor = Exception.class)
    void bindsStringKeysAndGeneratedFieldConstants(@Autowired SysChangeLogMapper changes,
                                                   @Autowired SysMenuMapper menus,
                                                    @Autowired SysFileResourceMapper files) {
        String id = "9007199254740993";
        assertThat(changes.selectAffectedDeptIds(id, id)).isNotNull();
        assertThat(changes.selectDictCodes("sys_normal_disable")).isNotEmpty().allMatch(String.class::isInstance);
        assertThat(changes.selectViewerRoles(UserConstants.ADMIN_USER_ID)).isNotEmpty();
        assertThat(menus.selectRolePermissions(List.of(UserConstants.ADMIN_ROLE_ID))).isNotNull();
        assertThat(menus.selectRolePermissions(List.of())).isEmpty();
        assertThat(changes.selectAuditObjects(ChangeObjectType.USER.getValue(), List.of(UserConstants.ADMIN_USER_ID)))
                .isNotEmpty();
        SysChangeLogQueryDto query = new SysChangeLogQueryDto().setObjectType(ChangeObjectType.USER.getValue()).setObjectId(id);
        assertThat(changes.selectChanges(query, List.of(ChangeObjectType.USER.getValue()), List.of(id),
                new DataScopePojo(), new DataScopePojo(), new DataScopePojo(), true, query.toPage())).isNotNull();
        assertThat(files.lockObjects("probe", List.of(id))).isNotNull();
        assertThat(files.lockOwnedFiles(List.of(id), new FileAccessPojo().setUserId(id))).isNotNull();
    }

    /** 验证独立 Feign 调用保留错误响应并在结束后清理调用上下文。 */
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
                .filter((Map.Entry<String, Collection<String>> header) -> "X-Probe-Trace".equalsIgnoreCase(header.getKey()))
                .flatMap((Map.Entry<String, Collection<String>> header) -> header.getValue().stream()).findFirst().orElseThrow();
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(logs.selectTrace(trace)).hasSize(1));
        SysOperLog entry = logs.selectOperLogById(logs.selectTrace(trace).getFirst().getId());
        assertThat(entry.getHttpStatus()).isEqualTo(503);
        assertThat(entry.getStatus()).isEqualTo(1);
        assertThat(entry.getJsonResult()).isEqualTo(error.contentUTF8());
        assertThat(entry.getErrorMsg()).isNotBlank();
    }

    /** 验证只记录已标注的方法并保留分支调用顺序。 */
    @Test
    void capturesOnlyAnnotatedMethodsAndKeepsBranchOrder() {
        ResponseEntity<R<String>> response = probe.start(URI.create("http://127.0.0.1:" + port), new StartRequest(BODY));
        String trace = response.getHeaders().getFirst(OperLogConstants.TRACE_HEADER);
        assertThat(trace).isNotBlank();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).as(response.getBody().getMsg()).isEqualTo(ErrorCodeEnums.SUCCESS.getValue());
        assertThat(response.getBody().getData()).isEqualTo(trace);
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(logs.selectTrace(trace)).hasSize(5));
        Map<String, List<SysOperLog>> nodes = logs.selectTrace(trace).stream()
                .collect(Collectors.groupingBy(SysOperLog::getTitle));
        SysOperLog root = nodes.get("调用入口").getFirst();
        SysOperLog a = logs.selectOperLogById(nodes.get("顺序调用").getFirst().getId());
        SysOperLog b = logs.selectOperLogById(nodes.get("保留调用").getFirst().getId());
        assertThat(root.getLogSource()).isEqualTo(LogSource.CONTROLLER.getValue());
        assertThat(root.getPreviousSysOperLogId()).isNull();
        assertThat(root.getClearable()).isTrue();
        assertThat(a.getLogSource()).isEqualTo(LogSource.FEIGN.getValue());
        assertThat(a.getPreviousSysOperLogId()).isEqualTo(root.getId());
        assertThat(a.getRequestBody()).isEqualTo(BODY);
        assertThat(a.getRequestHeaders()).contains("X-Probe", trace);
        assertThat(a.getOperParam()).contains("name", "A", "page", "3");
        assertThat(a.getResponseHeaders()).contains("recorded");
        assertThat(a.getJsonResult()).contains(trace);
        assertThat(a.getHttpStatus()).isEqualTo(200);
        assertThat(a.getBusinessCode()).isEqualTo(ErrorCodeEnums.SUCCESS.getValue());
        assertThat(b.getPreviousSysOperLogId()).isEqualTo(a.getId());
        assertThat(b.getClearable()).isFalse();
        assertThat(b.getStatus()).isEqualTo(1);
        assertThat(b.getBusinessCode()).isEqualTo(ErrorCodeEnums.FAIL.getValue());
        assertThat(b.getErrorMsg()).isEqualTo("业务失败");
        assertThat(nodes.get("并行调用")).hasSize(2).allSatisfy((SysOperLog node) -> {
            assertThat(node.getPreviousSysOperLogId()).isEqualTo(b.getId());
            assertThat(node.getParentSysOperLogId()).isEqualTo(root.getId());
            assertThat(node.getStatus()).isZero();
        });
        b.setClearable(true);
        logs.insertOperlog(b);
        assertThat(logs.deleteOperLogByIds(new String[]{b.getId()})).isZero();
        assertThat(logs.selectTrace(trace)).hasSize(5);
        assertThat(logs.selectOperLogById(b.getId()).getClearable()).isFalse();
    }
}
