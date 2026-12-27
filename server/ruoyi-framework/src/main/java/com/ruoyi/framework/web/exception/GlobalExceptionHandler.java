package com.ruoyi.framework.web.exception;

import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.exception.DemoModeException;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataAccessException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理器
 *
 * @author ruoyi
 */
@Log4j2
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 记录被拒绝的访问路径并提示权限不足。
     *
     * @param e 访问控制异常
     * @param request 触发鉴权的请求
     * @return 表示无访问权限的错误响应
     */
    @ExceptionHandler(AccessDeniedException.class)
    public R<?> handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',权限校验失败'{}'", requestURI, e.getMessage());
        return R.no(HttpStatus.FORBIDDEN, "没有权限，请联系管理员授权");
    }

    /**
     * 记录接口不支持的请求方法并返回方法错误。
     *
     * @param e 方法不匹配异常
     * @param request 调用接口的请求
     * @return 表示请求方法不受支持的错误响应
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R<?> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
                                                    HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',不支持'{}'请求", requestURI, e.getMethod());
        return R.no(HttpStatus.BAD_METHOD, "请求方法不支持");
    }

    /**
     * 记录业务处理失败的原因并保留业务指定的错误码。
     *
     * @param e 业务异常
     * @param request 发生异常的请求
     * @return 包含业务提示的错误响应
     */
    @ExceptionHandler(ServiceException.class)
    public R<?> handleServiceException(ServiceException e, HttpServletRequest request) {
        Integer code = e.getCode();
        if (code == null) {
            log.error(e.getMessage(), e);
            return R.no(e.getMessage());
        }
        log.warn("请求地址'{}',业务错误码'{}'", request.getRequestURI(), code);
        // 显式拆箱，避免命中 R.no(T data, String msg) 把业务码作为响应数据。
        return R.no(code.intValue(), e.getMessage());
    }

    /**
     * 记录数据库异常并向客户端隐藏底层实现细节。
     *
     * @param e 数据访问异常
     * @param request 发生异常的请求
     * @return 统一的数据操作失败提示
     */
    @ExceptionHandler(DataAccessException.class)
    public R<?> handleDataAccessException(DataAccessException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生数据异常.", requestURI, e);
        return R.no("数据处理失败，请联系管理员");
    }

    /**
     * 将找不到处理器或静态资源的请求转换为资源不存在提示。
     *
     * @param e 资源查找异常
     * @return 表示资源不存在的错误响应
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public R<?> handleMissingResource(NoResourceFoundException e) {
        return R.no(HttpStatus.NOT_FOUND, "请求的资源不存在");
    }

    /**
     * 将不支持的请求媒体类型转换为统一错误提示。
     *
     * @param e 媒体类型不兼容异常
     * @return 表示请求格式不受支持的错误响应
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public R<?> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException e) {
        return R.no(HttpStatus.UNSUPPORTED_TYPE, "请使用 application/json 提交请求");
    }

    /**
     * 处理请求体解析或参数绑定失败，避免向客户端暴露内部类型。
     *
     * @param e 请求格式或参数异常
     * @return 表示请求参数无效的错误响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public R<?> handleInvalidBody(HttpMessageNotReadableException e) {
        return R.no(HttpStatus.BAD_REQUEST, "请提供有效的 JSON 请求体并检查字段类型");
    }

    /**
     * 记录未被专用处理器处理的运行时异常。
     *
     * @param e 运行时异常
     * @param request 发生异常的请求
     * @return 包含异常提示的失败响应
     */
    @ExceptionHandler(RuntimeException.class)
    public R<?> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生未知异常.", requestURI, e);
        return R.no(e.getMessage());
    }

    /**
     * 记录其余请求异常并统一生成失败响应。
     *
     * @param e 待处理的异常
     * @param request 发生异常的请求
     * @return 包含异常提示的失败响应
     */
    @ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生系统异常.", requestURI, e);
        return R.no(e.getMessage());
    }

    /**
     * 从校验错误中提取首条有效提示。
     *
     * @param e 参数校验异常
     * @return 包含校验提示或默认提示的错误响应
     */
    @ExceptionHandler(BindException.class)
    public R<?> handleBindException(BindException e) {
        String message = e.getAllErrors().stream().map((ObjectError error) -> error.getDefaultMessage())
                .filter(StringUtils::isNotBlank).findFirst().orElse("请求参数校验失败");
        return R.no(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * 告知客户端演示模式下禁止执行当前操作。
     *
     * @param e 演示模式限制异常
     * @return 表示操作受限的错误响应
     */
    @ExceptionHandler(DemoModeException.class)
    public R<?> handleDemoModeException(DemoModeException e) {
        return R.no("演示模式，不允许操作");
    }
}
