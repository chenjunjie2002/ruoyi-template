package com.ruoyi.framework.aspectj;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.BusinessStatus;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.OperatorType;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import com.xxl.job.core.context.XxlJobContext;
import com.xxl.job.core.handler.annotation.XxlJob;
import feign.Capability;
import feign.Client;
import feign.InvocationHandlerFactory;
import feign.Request;
import feign.RequestTemplate;
import feign.Response;
import feign.Target;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.MarkerManager;
import org.apache.skywalking.apm.toolkit.trace.TraceContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.MDC;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Description;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.ruoyi.common.constant.OperLogConstants.*;

/** MVC 和 OpenFeign 仅记录 @Log 方法。XXL-JOB 执行器以 @XxlJob 方法为调用入口。 */
@Component
@Aspect
@Log4j2
@RequiredArgsConstructor
public class LogAspect implements HandlerInterceptor, Capability, SmartInitializingSingleton {
    public static final String REQUEST_LOG = LogAspect.class.getName() + ".entry";
    private static final ThreadLocal<CallContext> CALL = new ThreadLocal<CallContext>();
    private static final ThreadLocal<SysOperLog> OUTBOUND = new ThreadLocal<SysOperLog>();
    private final AsyncFactory delivery;
    private final ObjectMapper mapper;
    private final ConfigurableListableBeanFactory beans;

    @Value("${spring.application.name:${ruoyi.name}}")
    private String serviceName;

    /** 只保存不可变值。子任务继承提交瞬间的前序节点，完成后仅推进本分支。 */
    public record CallContext(String traceId, String parentId, String previousId,
                              String ip, String userName, String deptName, boolean job) {
        CallContext enter(String nodeId) {
            return new CallContext(traceId, nodeId, nodeId, ip, userName, deptName, job);
        }

        CallContext advance(String nodeId) {
            return new CallContext(traceId, parentId, nodeId, ip, userName, deptName, job);
        }
    }

    public static CallContext currentCall() {
        return CALL.get();
    }

    public static void setCall(CallContext context) {
        if (context == null) {
            CALL.remove();
        } else {
            CALL.set(context);
        }
    }

    @Override
    public void afterSingletonsInstantiated() {
        Set<String> names = new LinkedHashSet<String>(Arrays.asList(beans.getBeanDefinitionNames()));
        names.addAll(Arrays.asList(beans.getSingletonNames()));
        for (String name : names) {
            Class<?> type = beans.getType(name, false);
            // 按接口代理的业务对象只暴露 JDK 代理类型。检查已创建的目标，不触发懒加载。
            Object singleton = beans.getSingleton(name);
            if (AopUtils.isJdkDynamicProxy(singleton)) {
                type = AopUtils.getTargetClass(singleton);
            }
            if (type == null || !type.getName().startsWith("com.ruoyi.")) {
                continue;
            }
            Class<?> userClass = ClassUtils.getUserClass(type);
            boolean controller = AnnotatedElementUtils.hasAnnotation(userClass, Controller.class);
            boolean feign = userClass.isInterface() && AnnotatedElementUtils.hasAnnotation(userClass, FeignClient.class);
            ReflectionUtils.doWithMethods(userClass, (Method method) -> {
                if (!AnnotatedElementUtils.hasAnnotation(method, Log.class)) {
                    return;
                }
                if ((!controller && !feign) || !AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class)) {
                    throw new IllegalStateException("@Log 只能标注控制层或 Feign 接口方法 " + method);
                }
            }, ReflectionUtils.USER_DECLARED_METHODS);
        }
    }

    private static String traceId() {
        String traceId = TraceContext.traceId();
        if (StrUtil.isBlank(traceId) || StrUtil.equalsAnyIgnoreCase(traceId, "N/A", "Ignored_Trace")) {
            return IdWorker.getIdStr();
        }
        return traceId;
    }

    private CallContext root(String ip) {
        String userName = null;
        String deptName = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser user && user.getUser() != null) {
            userName = user.getUsername();
            if (user.getUser().getDept() != null) {
                deptName = user.getUser().getDept().getDeptName();
            }
        }
        return new CallContext(traceId(), null, null, StrUtil.subPre(ip, 128), userName, deptName, false);
    }

    private SysOperLog start(CallContext context, Method method, String source, String service) {
        SysOperLog entry = new SysOperLog();
        entry.setId(IdWorker.getIdStr());
        entry.setOperTime(new Date());
        entry.setTraceId(context.traceId());
        entry.setParentSysOperLogId(context.parentId());
        entry.setPreviousSysOperLogId(context.previousId());
        entry.setLogSource(source);
        entry.setServiceName(service);
        entry.setOperIp(context.ip());
        entry.setOperName(context.userName());
        entry.setDeptName(context.deptName());
        entry.setMethod(method.getDeclaringClass().getName() + "." + method.getName() + "()");
        return entry;
    }

    private SysOperLog start(CallContext context, Method method, Log annotation, String source, String service) {
        SysOperLog entry = start(context, method, source, service);
        entry.setTitle(annotation.title());
        entry.setBusinessType(annotation.businessType().getValue());
        entry.setOperatorType((context.job() ? OperatorType.JOB : annotation.operatorType()).getValue());
        entry.setClearable(annotation.clearable());
        return entry;
    }

    /** 调度器会复用执行线程。每次执行建立独立入口，显式失败和抛出异常都要记下。 */
    @Around(value = "@annotation(job)", argNames = "point,job")
    public Object recordJob(ProceedingJoinPoint point, XxlJob job) throws Throwable {
        XxlJobContext execution = XxlJobContext.getXxlJobContext();
        if (execution == null) {
            return point.proceed();
        }
        CallContext outer = currentCall();
        String oldTrace = MDC.get(TRACE_ID);
        CallContext context = new CallContext(traceId(), null, null, null, JOB_OPERATOR, null, true);
        Method method = ((MethodSignature) point.getSignature()).getMethod();
        SysOperLog entry = start(context, method, XXL_JOB, serviceName);
        Description description = method.getAnnotation(Description.class);
        entry.setTitle(StrUtil.subPre(description == null ? job.value() : description.value(), TITLE_MAX_LENGTH));
        entry.setBusinessType(BusinessType.OTHER.getValue());
        entry.setOperatorType(OperatorType.JOB.getValue());
        entry.setClearable(true);
        entry.setOperParam(json(Map.of("handler", job.value(), "jobId", String.valueOf(execution.getJobId()),
                "logId", String.valueOf(execution.getLogId()), "param", StrUtil.nullToEmpty(execution.getJobParam()),
                "shardIndex", execution.getShardIndex(), "shardTotal", execution.getShardTotal())));
        setCall(context.enter(entry.getId()));
        MDC.put(TRACE_ID, context.traceId());
        Throwable failure = null;
        try {
            return point.proceed();
        } catch (Throwable e) {
            failure = e;
            throw e;
        } finally {
            restoreCall(outer, oldTrace);
            int code = failure == null ? execution.getHandleCode() : XxlJobContext.HANDLE_CODE_FAIL;
            String message = failure == null ? execution.getHandleMsg() : failure.getMessage();
            entry.setJsonResult(json(Map.of("code", code, "msg", StrUtil.nullToEmpty(message))));
            finish(entry, failure);
        }
    }

    private static void restoreCall(CallContext context, String trace) {
        setCall(context);
        if (trace == null) {
            MDC.remove(TRACE_ID);
        } else {
            MDC.put(TRACE_ID, trace);
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 错误或异步二次分派不会再次经过入口过滤器，不能在分派线程上新建上下文。
        if (request.getDispatcherType() != DispatcherType.REQUEST
                || !(handler instanceof HandlerMethod method) || request.getAttribute(REQUEST_LOG) != null) {
            return true;
        }
        try {
            CallContext context = root(IpUtils.getIpAddr(request));
            MDC.put(TRACE_ID, context.traceId());
            response.setHeader(TRACE_HEADER, context.traceId());
            setCall(context);
            Log annotation = method.getMethodAnnotation(Log.class);
            if (annotation == null) {
                return true;
            }
            SysOperLog entry = start(context, method.getMethod(), annotation, CONTROLLER, serviceName);
            request.setAttribute(REQUEST_LOG, entry);
            setCall(context.enter(entry.getId()));
            entry.setOperUrl(request.getRequestURI());
            entry.setRequestMethod(request.getMethod());
            Map<String, List<String>> headers = new LinkedHashMap<String, List<String>>();
            Collections.list(request.getHeaderNames()).forEach((String key) ->
                    headers.put(key, Collections.list(request.getHeaders(key))));
            entry.setRequestHeaders(json(headers));
            Map<String, Object> parameters = new LinkedHashMap<String, Object>();
            parameters.put("path", request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE));
            parameters.put("params", request.getParameterMap());
            entry.setOperParam(json(parameters));
            if (StrUtil.startWithIgnoreCase(request.getContentType(), "multipart/")) {
                List<Map<String, Object>> files = new ArrayList<Map<String, Object>>();
                for (Part part : request.getParts()) {
                    if (part.getSubmittedFileName() != null) {
                        files.add(file(part.getSubmittedFileName(), part.getContentType(), part.getSize()));
                    }
                }
                entry.setRequestBody(json(files));
            } else if (!isText(request.getContentType()) && request.getContentLengthLong() > 0) {
                entry.setRequestBody(fileInfo(request.getHeader("Content-Disposition"),
                        request.getContentType(), request.getContentLengthLong()));
            }
        } catch (Exception e) {
            log.warn("操作日志请求采集失败", e);
        }
        return true;
    }

    /** 文件导入只保留元数据，避免将整份表格的 Base64 内容写入操作日志。 */
    @Before("@annotation(com.ruoyi.common.annotation.Log) && args(importDto)")
    public void captureImport(SysUserImportDto importDto) {
        RequestAttributes request = RequestContextHolder.getRequestAttributes();
        if (request != null && request.getAttribute(REQUEST_LOG, RequestAttributes.SCOPE_REQUEST) instanceof SysOperLog entry) {
            entry.setRequestBody(json(Map.of("size", importDto.getFile().length,
                    SysUserImportDto.Fields.updateSupport, importDto.isUpdateSupport())));
        }
    }

    public void finish(SysOperLog entry, Throwable error) {
        try {
            entry.setCostTime(Math.max(0L, System.currentTimeMillis() - entry.getOperTime().getTime()));
            boolean failed = error != null || entry.getHttpStatus() != null && entry.getHttpStatus() >= 400;
            if (error != null) {
                entry.setErrorMsg(error.toString());
            }
            String body = entry.getJsonResult();
            if (StrUtil.isNotBlank(body) && body.stripLeading().startsWith("{")) {
                try {
                    JsonNode result = mapper.readTree(body);
                    JsonNode code = result.path("code");
                    if (code.canConvertToInt() || code.isTextual() && StrUtil.isNumeric(code.textValue())) {
                        entry.setBusinessCode(code.asInt());
                        failed |= entry.getBusinessCode() != R.SUCCESS;
                    }
                    if (failed && StrUtil.isBlank(entry.getErrorMsg())) {
                        entry.setErrorMsg(result.path("msg").asText(null));
                    }
                } catch (JsonProcessingException ignored) {
                    // 第三方纯文本可能以左花括号开头，保留原文，沿用 HTTP 结果。
                }
            }
            entry.setStatus((failed ? BusinessStatus.FAIL : BusinessStatus.SUCCESS).getValue());
            delivery.recordOper(entry);
        } catch (RuntimeException e) {
            log.error("操作日志处理失败，编号 {}", entry.getId(), e);
        }
    }

    public String json(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("操作日志序列化失败", e);
            return null;
        }
    }

    private Map<String, Object> file(String name, String type, long size) {
        Map<String, Object> info = new LinkedHashMap<String, Object>();
        info.put("name", name);
        info.put("contentType", type);
        info.put("size", size);
        return info;
    }

    public String fileInfo(String disposition, String type, long size) {
        String name = null;
        if (StrUtil.isNotBlank(disposition)) {
            try {
                name = ContentDisposition.parse(disposition).getFilename();
            } catch (IllegalArgumentException e) {
                // 非标准头仍保存在原始响应头中，不能影响文件下载。
                log.debug("无法解析文件名", e);
            }
        }
        return json(file(name, type, size));
    }

    public static boolean isText(String type) {
        if (StrUtil.isBlank(type)) {
            return false;
        }
        String mime = StrUtil.subBefore(type, ';', false).trim().toLowerCase(Locale.ROOT);
        return mime.startsWith("text/") && !MediaType.TEXT_EVENT_STREAM_VALUE.equals(mime)
                || mime.endsWith("json") || mime.endsWith("xml") || mime.endsWith("javascript")
                || MediaType.APPLICATION_FORM_URLENCODED_VALUE.equals(mime);
    }

    /** 包住整个 Feign 方法，编码、连接及解码异常均记入同一个节点。 */
    @Override
    public InvocationHandlerFactory enrich(InvocationHandlerFactory factory) {
        return (Target target, Map<Method, InvocationHandlerFactory.MethodHandler> dispatch) -> {
            InvocationHandler delegate = factory.create(target, dispatch);
            return (Object proxy, Method method, Object[] args) -> {
                Log annotation = method.getAnnotation(Log.class);
                if (annotation == null) {
                    SysOperLog parent = OUTBOUND.get();
                    if (parent == null) {
                        return delegate.invoke(proxy, method, args);
                    }
                    // 在编码器或拦截器内触发的未标注请求不能覆盖外层报文。
                    OUTBOUND.remove();
                    try {
                        return delegate.invoke(proxy, method, args);
                    } finally {
                        OUTBOUND.set(parent);
                    }
                }
                CallContext outer = currentCall();
                CallContext context = outer == null ? root(null) : outer;
                SysOperLog previous = OUTBOUND.get();
                String oldTrace = MDC.get(TRACE_ID);
                SysOperLog entry = start(context, method, annotation, FEIGN, target.name());
                OUTBOUND.set(entry);
                setCall(context.enter(entry.getId()));
                MDC.put(TRACE_ID, context.traceId());
                Throwable failure = null;
                try {
                    captureArguments(entry, method, args);
                    return delegate.invoke(proxy, method, args);
                } catch (Throwable e) {
                    failure = e;
                    throw e;
                } finally {
                    if (previous == null) {
                        OUTBOUND.remove();
                    } else {
                        OUTBOUND.set(previous);
                    }
                    restoreCall(outer == null ? null : outer.advance(entry.getId()), oldTrace);
                    finish(entry, failure);
                }
            };
        };
    }

    private void captureArguments(SysOperLog entry, Method method, Object[] args) {
        if (args == null) {
            return;
        }
        try {
            Map<String, Object> path = new LinkedHashMap<String, Object>();
            Map<String, Object> parts = new LinkedHashMap<String, Object>();
            Parameter[] params = method.getParameters();
            for (int i = 0; i < params.length; i++) {
                PathVariable variable = params[i].getAnnotation(PathVariable.class);
                if (variable != null) {
                    path.put(StrUtil.firstNonBlank(variable.name(), variable.value(), params[i].getName()), args[i]);
                }
                RequestPart part = params[i].getAnnotation(RequestPart.class);
                if (part != null) {
                    String name = StrUtil.firstNonBlank(part.name(), part.value(), params[i].getName());
                    parts.put(name, partInfo(name, args[i]));
                }
            }
            if (!path.isEmpty()) {
                entry.setOperParam(json(Map.of("path", path)));
                if (entry.getTitle().contains("{")) {
                    entry.setTitle(StrUtil.subPre(StrUtil.format(entry.getTitle(), path), TITLE_MAX_LENGTH));
                }
            }
            if (!parts.isEmpty()) {
                entry.setRequestBody(json(parts));
            }
        } catch (RuntimeException e) {
            log.warn("Feign 参数采集失败，编号 {}", entry.getId(), e);
        }
    }

    private Object partInfo(String name, Object value) {
        if (value instanceof MultipartFile upload) {
            return file(upload.getOriginalFilename(), upload.getContentType(), upload.getSize());
        }
        if (value instanceof byte[] data) {
            return file(name, MediaType.APPLICATION_OCTET_STREAM_VALUE, data.length);
        }
        if (value instanceof File upload) {
            return file(upload.getName(), MediaType.APPLICATION_OCTET_STREAM_VALUE, upload.length());
        }
        if (value instanceof Object[] items) {
            return Arrays.stream(items).map((Object item) -> partInfo(name, item)).toList();
        }
        if (value instanceof Collection<?> items) {
            return items.stream().map((Object item) -> partInfo(name, item)).toList();
        }
        return value;
    }

    /** 装饰实际 HTTP 传输，保留已有编码器、解码器、超时和重试策略。 */
    @Override
    public Client enrich(Client client) {
        return (Request request, Request.Options options) -> {
            CallContext context = currentCall();
            SysOperLog entry = OUTBOUND.get();
            if (context == null || entry == null) {
                return execute(client, request, options);
            }
            Map<String, Collection<String>> headers = new TreeMap<String, Collection<String>>(String.CASE_INSENSITIVE_ORDER);
            headers.putAll(request.headers());
            headers.put(TRACE_HEADER, List.of(context.traceId()));
            Request outgoing = Request.create(request.httpMethod(), request.url(), headers,
                    request.body(), request.charset(), request.requestTemplate());
            try {
                entry.setRequestMethod(request.httpMethod().name());
                entry.setOperUrl(StrUtil.subBefore(request.url(), '?', false));
                entry.setRequestHeaders(json(headers));
                Map<String, Object> parameters = new LinkedHashMap<String, Object>();
                if (entry.getOperParam() != null) {
                    JsonNode path = mapper.readTree(entry.getOperParam()).get("path");
                    if (path != null) {
                        parameters.put("path", path);
                    }
                }
                UriComponents uri = UriComponentsBuilder.fromUriString(request.url()).build(true);
                parameters.put("params", uri.getQueryParams());
                entry.setOperParam(json(parameters));
                String type = header(headers, "Content-Type");
                if (request.body() != null && entry.getRequestBody() == null) {
                    entry.setRequestBody(isText(type) || request.charset() != null && StrUtil.isBlank(type)
                            ? new String(request.body(), Objects.requireNonNullElse(request.charset(), StandardCharsets.UTF_8))
                            : fileInfo(header(headers, "Content-Disposition"), type, request.length()));
                }
            } catch (Exception e) {
                log.warn("Feign 请求采集失败，编号 {}", entry.getId(), e);
            }
            Response response = execute(client, outgoing, options);
            entry.setHttpStatus(response.status());
            entry.setResponseHeaders(json(response.headers()));
            if (response.body() == null) {
                return response;
            }
            String type = header(response.headers(), "Content-Type");
            String disposition = header(response.headers(), "Content-Disposition");
            if (!isText(type) || StrUtil.isNotBlank(disposition)) {
                entry.setJsonResult(fileInfo(disposition, type, Objects.requireNonNullElse(response.body().length(), -1)));
                return response;
            }
            // Feign 的响应流只能读取一次。交给原解码器的是相同字节，文件、SSE 不进入此分支。
            try (Response.Body body = response.body()) {
                byte[] data = body.asInputStream().readAllBytes();
                try {
                    entry.setJsonResult(new String(data, response.charset()));
                } catch (RuntimeException e) {
                    entry.setJsonResult(new String(data, StandardCharsets.UTF_8));
                }
                return response.toBuilder().body(data).build();
            }
        };
    }

    /** 彩色摘要关联 Trace ID。请求和响应详情由 OpenFeign 按 loggerLevel 输出。 */
    private Response execute(Client client, Request request, Request.Options options) throws IOException {
        RequestTemplate template = request.requestTemplate();
        String method = template == null || template.methodMetadata() == null
                ? "-" : template.methodMetadata().configKey();
        String trace = StrUtil.blankToDefault(MDC.get(TRACE_ID), "-");
        long start = System.nanoTime();
        log.info(MarkerManager.getMarker(FEIGN_REQUEST), "[Feign] → {} {} traceId={}", request.httpMethod(), method, trace);
        try {
            Response response = client.execute(request, options);
            long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (response.status() >= 400) {
                log.warn(MarkerManager.getMarker(FEIGN_FAILURE), "[Feign] ← {} HTTP {} {}ms traceId={}",
                        method, response.status(), ms, trace);
            } else {
                log.info(MarkerManager.getMarker(FEIGN_SUCCESS), "[Feign] ← {} HTTP {} {}ms traceId={}",
                        method, response.status(), ms, trace);
            }
            return response;
        } catch (IOException | RuntimeException e) {
            log.warn(MarkerManager.getMarker(FEIGN_FAILURE), "[Feign] ← {} {} {}ms traceId={}",
                    method, e.getClass().getSimpleName(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), trace);
            throw e;
        }
    }

    private static String header(Map<String, Collection<String>> headers, String name) {
        return headers.entrySet().stream().filter((Map.Entry<String, Collection<String>> e) -> name.equalsIgnoreCase(e.getKey()))
                .flatMap((Map.Entry<String, Collection<String>> e) -> e.getValue().stream()).findFirst().orElse(null);
    }
}
