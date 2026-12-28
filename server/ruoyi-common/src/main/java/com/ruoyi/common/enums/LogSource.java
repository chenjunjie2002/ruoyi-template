package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 操作日志节点的调用来源。 */
@Getter
@AllArgsConstructor
public enum LogSource implements IEnums<String, String> {
    /** Controller（CONTROLLER） */
    CONTROLLER("Controller", "CONTROLLER"),
    /** Feign（FEIGN） */
    FEIGN("Feign", "FEIGN"),
    /** 定时任务（XXL_JOB） */
    XXL_JOB("定时任务", "XXL_JOB");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
