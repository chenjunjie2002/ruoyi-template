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
 * 响应信息主体
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class R<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 成功
     */
    public static final int SUCCESS = ErrorCodeEnums.SUCCESS.getValue();

    /**
     * 失败
     */
    public static final int FAIL = ErrorCodeEnums.FAIL.getValue();

    private int code;

    private String msg;

    private T data;

    /** 写入未命中时交给统一异常处理，避免返回空的成功响应。 */
    public static R<Void> changed(int affectedRows) {
        if (affectedRows <= 0) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        return ok();
    }

    /** 列表打开后记录可能已删除。仅必需单条详情使用此契约。 */
    public static <T> R<T> detail(T data) {
        if (data == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return ok(data);
    }

    public static <T> R<T> ok() {
        return restResult(null, SUCCESS, "操作成功");
    }

    public static <T> R<T> ok(T data) {
        return restResult(data, SUCCESS, "操作成功");
    }

    public static <T> R<T> ok(T data, String msg) {
        return restResult(data, SUCCESS, msg);
    }

    public static <T> R<T> no() {
        return restResult(null, FAIL, "操作失败");
    }

    public static <T> R<T> no(String msg) {
        return restResult(null, FAIL, msg);
    }

    public static <T> R<T> no(T data) {
        return restResult(data, FAIL, "操作失败");
    }

    public static <T> R<T> no(T data, String msg) {
        return restResult(data, FAIL, msg);
    }

    public static <T> R<T> no(int code, String msg) {
        return restResult(null, code, msg);
    }

    private static <T> R<T> restResult(T data, int code, String msg) {
        R<T> apiResult = new R<T>();
        apiResult.setCode(code);
        apiResult.setData(data);
        apiResult.setMsg(msg);
        return apiResult;
    }

    public static <T> Boolean isError(R<T> ret) {
        return !isSuccess(ret);
    }

    public static <T> Boolean isSuccess(R<T> ret) {
        return R.SUCCESS == ret.getCode();
    }
}
