package com.ruoyi.common.core.domain;

import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.io.Serial;
import java.io.Serializable;

/**
 * 统一业务响应，调用方根据 code 判断操作结果。
 * 成功响应保留 data 键。无回显时其值为 null，其他允许 null 的情况见对应接口的返回说明。
 *
 * @param <T> 业务数据类型，无数据时使用 Void
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class R<T> implements Serializable {
    /** Java 序列化版本标识 */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务状态码，200 表示成功，其他值结合 msg 判断原因
     *
     * @required
     * @NotNull
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    private int code;

    /**
     * 操作结果提示或失败原因
     *
     * @required
     * @NotNull
     */
    private String msg;

    /**
     * 业务数据
     *
     * @required
     */
    private T data;

    /**
     * 校验写入影响的行数，未命中时交由统一异常处理。
     *
     * @param affectedRows 本次写入影响的行数
     * @return 无业务数据的成功响应
     * @throws ServiceException 写入未影响任何记录
     */
    public static R<Void> changed(int affectedRows) {
        if (affectedRows <= 0) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        return ok();
    }

    /**
     * 构建必需的单条详情响应，记录已不存在时报告版本冲突。
     *
     * @param <T> 响应中的业务数据类型
     * @param data 查到的详情，缺失时为 null
     * @return 包含该记录的成功响应
     * @throws ServiceException 必需的详情不存在
     */
    public static <T> R<T> detail(T data) {
        if (data == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return ok(data);
    }

    /**
     * 构建无业务数据的成功响应。
     *
     * @param <T> 响应中的业务数据类型
     * @return 业务码为 200 的成功响应
     */
    public static <T> R<T> ok() {
        return restResult(null, ErrorCodeEnums.SUCCESS.getValue(), ErrorCodeEnums.SUCCESS.getLabel());
    }

    /**
     * 构建带业务数据的成功响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param data 业务数据
     * @return 业务码为 200 的成功响应
     */
    public static <T> R<T> ok(T data) {
        return restResult(data, ErrorCodeEnums.SUCCESS.getValue(), ErrorCodeEnums.SUCCESS.getLabel());
    }

    /**
     * 构建带数据和自定义提示的成功响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param data 业务数据
     * @param msg 返回给调用方的提示
     * @return 业务码为 200 的成功响应
     */
    public static <T> R<T> ok(T data, String msg) {
        return restResult(data, ErrorCodeEnums.SUCCESS.getValue(), msg);
    }

    /**
     * 构建无业务数据的失败响应。
     *
     * @param <T> 响应中的业务数据类型
     * @return 使用默认失败码的失败响应
     */
    public static <T> R<T> no() {
        return restResult(null, ErrorCodeEnums.FAIL.getValue(), ErrorCodeEnums.FAIL.getLabel());
    }

    /**
     * 构建带自定义提示的失败响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param msg 返回给调用方的提示
     * @return 使用默认失败码的失败响应
     */
    public static <T> R<T> no(String msg) {
        return restResult(null, ErrorCodeEnums.FAIL.getValue(), msg);
    }

    /**
     * 构建带业务数据的失败响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param data 随错误返回的业务数据
     * @return 使用默认失败码的失败响应
     */
    public static <T> R<T> no(T data) {
        return restResult(data, ErrorCodeEnums.FAIL.getValue(), ErrorCodeEnums.FAIL.getLabel());
    }

    /**
     * 构建带数据和自定义提示的失败响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param data 随错误返回的业务数据
     * @param msg 返回给调用方的提示
     * @return 使用默认失败码的失败响应
     */
    public static <T> R<T> no(T data, String msg) {
        return restResult(data, ErrorCodeEnums.FAIL.getValue(), msg);
    }

    /**
     * 构建指定业务码和提示的失败响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param code 业务错误码
     * @param msg 返回给调用方的提示
     * @return 使用传入业务码的失败响应
     */
    public static <T> R<T> no(int code, String msg) {
        return restResult(null, code, msg);
    }

    /**
     * 使用指定的业务码、提示和数据构建响应。
     *
     * @param <T> 响应中的业务数据类型
     * @param data 业务数据
     * @param code 业务状态码
     * @param msg 返回给调用方的提示
     * @return 填充后的统一响应
     */
    private static <T> R<T> restResult(T data, int code, String msg) {
        R<T> apiResult = new R<T>();
        apiResult.setCode(code);
        apiResult.setData(data);
        apiResult.setMsg(msg);
        return apiResult;
    }

    /**
     * 判断调用是否未返回成功业务码。
     *
     * @param <T> 响应中的业务数据类型
     * @param ret 待检查的响应
     * @return 响应为空或业务码不为 200 时返回 true
     */
    public static <T> Boolean isError(R<T> ret) {
        return !isSuccess(ret);
    }

    /**
     * 判断调用是否返回成功业务码。
     *
     * @param <T> 响应中的业务数据类型
     * @param ret 待检查的响应
     * @return 响应非空且业务码为 200 时返回 true
     */
    public static <T> Boolean isSuccess(R<T> ret) {
        return ErrorCodeEnums.SUCCESS.getValue() == ret.getCode();
    }
}
