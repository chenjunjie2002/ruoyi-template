package com.ruoyi.common.enums;

import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 操作日志节点的调用来源。 */
@Getter
@AllArgsConstructor
public enum LogSource implements IEnums<String, String> {
    /** Controller（CONTROLLER） */
    CONTROLLER("Controller", OperLogConstants.CONTROLLER),
    /** Feign（FEIGN） */
    FEIGN("Feign", OperLogConstants.FEIGN),
    /** 定时任务（XXL_JOB） */
    XXL_JOB("定时任务", OperLogConstants.XXL_JOB);

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
