package com.ruoyi.common.exception;

import com.ruoyi.common.enums.ErrorCodeEnums;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 业务异常
 *
 * @author ruoyi
 */
@Getter
@NoArgsConstructor
@Accessors(chain = true)
public final class ServiceException extends RuntimeException {
    /** Java 序列化版本标识 */
    private static final long serialVersionUID = 1L;

    /**
     * 错误码
     *
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    private Integer code;

    /**
     * 错误提示
     */
    @Setter
    private String message;

    /**
     * 错误明细，内部调试错误
     */
    @Setter
    private String detailMessage;

    /**
     * 从业务错误枚举读取错误码和默认提示。
     *
     * @param error 业务错误定义
     */
    public ServiceException(ErrorCodeEnums error) {
        this(error.getLabel(), error.getValue());
    }

    /**
     * 使用自定义提示创建业务异常。
     *
     * @param message 业务失败提示
     */
    public ServiceException(String message) {
        this.message = message;
    }

    /**
     * 使用指定的错误码和提示创建业务异常。
     *
     * @param message 业务失败提示
     * @param code 业务错误码
     */
    public ServiceException(String message, Integer code) {
        this.message = message;
        this.code = code;
    }
}