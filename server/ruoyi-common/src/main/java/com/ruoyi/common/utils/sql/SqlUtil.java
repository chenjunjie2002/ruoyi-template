package com.ruoyi.common.utils.sql;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;

/**
 * sql操作工具类
 *
 * @author ruoyi
 */
public class SqlUtil {
    /**
     * 仅支持字母、数字、下划线、空格、逗号、小数点（支持多个字段排序）
     */
    public static String SQL_PATTERN = "[a-zA-Z0-9_\\ \\,\\.]+";

    /**
     * 限制orderBy最大长度
     */
    private static final int ORDER_BY_MAX_LENGTH = 500;

    /**
     * 校验排序表达式的允许字符和长度，违规时抛出业务异常。
     *
     * @param value 待校验的排序表达式
     * @return 通过检查的原始排序表达式
     */
    public static String escapeOrderBySql(String value) {
        if (StringUtils.isNotEmpty(value) && !isValidOrderBySql(value)) {
            throw new ServiceException("参数不符合规范，不能进行查询");
        }
        if (StringUtils.length(value) > ORDER_BY_MAX_LENGTH) {
            throw new ServiceException("参数已超过最大限制，不能进行查询");
        }
        return value;
    }

    /**
     * 按排序字符白名单匹配表达式。
     *
     * @param value 待校验的排序表达式
     * @return 仅包含允许字符时为 true
     */
    public static boolean isValidOrderBySql(String value) {
        return value.matches(SQL_PATTERN);
    }
}
