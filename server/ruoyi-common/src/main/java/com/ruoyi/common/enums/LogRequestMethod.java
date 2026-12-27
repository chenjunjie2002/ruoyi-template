package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 操作日志筛选器支持的 HTTP 请求方法。 */
@Getter
@AllArgsConstructor
public enum LogRequestMethod implements IEnums<String, String> {
    /** 查询（GET） */
    GET("查询", "GET"),
    /** 提交（POST） */
    POST("提交", "POST"),
    /** 替换（PUT） */
    PUT("替换", "PUT"),
    /** 删除（DELETE） */
    DELETE("删除", "DELETE"),
    /** 局部更新（PATCH） */
    PATCH("局部更新", "PATCH"),
    /** 读取响应头（HEAD） */
    HEAD("读取响应头", "HEAD"),
    /** 查询可用方法（OPTIONS） */
    OPTIONS("查询可用方法", "OPTIONS");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
