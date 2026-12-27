package com.ruoyi.common.exception;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 全局异常
 *
 * @author ruoyi
 */
@Getter
@Setter
@NoArgsConstructor
@Accessors(chain = true)
public class GlobalException extends RuntimeException {
    /** Java 序列化版本标识 */
    private static final long serialVersionUID = 1L;

    /**
     * 错误提示
     */
    private String message;

    /** 供服务端定位错误的详细信息 */
    private String detailMessage;

    /**
     * 创建带用户提示的全局异常。
     *
     * @param message 展示给用户的错误提示
     */
    public GlobalException(String message) {
        this.message = message;
    }
}