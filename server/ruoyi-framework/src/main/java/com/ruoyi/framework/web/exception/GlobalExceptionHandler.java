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
     * 权限校验异常
     */
    @ExceptionHandler(AccessDeniedException.class)
    public R<?> handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',权限校验失败'{}'", requestURI, e.getMessage());
        return R.no(HttpStatus.FORBIDDEN, "没有权限，请联系管理员授权");
    }

    /**
     * 请求方式不支持
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R<?> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
                                                    HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',不支持'{}'请求", requestURI, e.getMethod());
        return R.no(HttpStatus.BAD_METHOD, "请求方法不支持");
    }

    /**
     * 业务异常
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
     * 数据库异常
     */
    @ExceptionHandler(DataAccessException.class)
    public R<?> handleDataAccessException(DataAccessException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生数据异常.", requestURI, e);
        return R.no("数据处理失败，请联系管理员");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public R<?> handleMissingResource(NoResourceFoundException e) {
        return R.no(HttpStatus.NOT_FOUND, "请求的资源不存在");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public R<?> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException e) {
        return R.no(HttpStatus.UNSUPPORTED_TYPE, "请使用 application/json 提交请求");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public R<?> handleInvalidBody(HttpMessageNotReadableException e) {
        return R.no(HttpStatus.BAD_REQUEST, "请提供有效的 JSON 请求体并检查字段类型");
    }

    /**
     * 拦截未知的运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public R<?> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生未知异常.", requestURI, e);
        return R.no(e.getMessage());
    }

    /**
     * 系统异常
     */
    @ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址'{}',发生系统异常.", requestURI, e);
        return R.no(e.getMessage());
    }

    @ExceptionHandler(BindException.class)
    public R<?> handleBindException(BindException e) {
        String message = e.getAllErrors().stream().map((ObjectError error) -> error.getDefaultMessage())
                .filter(StringUtils::isNotBlank).findFirst().orElse("请求参数校验失败");
        return R.no(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * 演示模式异常
     */
    @ExceptionHandler(DemoModeException.class)
    public R<?> handleDemoModeException(DemoModeException e) {
        return R.no("演示模式，不允许操作");
    }
}
