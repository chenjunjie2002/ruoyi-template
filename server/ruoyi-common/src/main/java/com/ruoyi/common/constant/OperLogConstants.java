package com.ruoyi.common.constant;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/** 操作日志的来源、投递方式及调用链标识。 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OperLogConstants {
    /** 由控制器接收的请求节点 */
    public static final String CONTROLLER = "CONTROLLER";
    /** 由 OpenFeign 发起的远程调用节点 */
    public static final String FEIGN = "FEIGN";
    /** 由调度平台触发的任务节点 */
    public static final String XXL_JOB = "XXL_JOB";
    /** 定时任务写入操作日志时使用的操作人名称 */
    public static final String JOB_OPERATOR = "XXL-JOB";
    /** 远程调用开始时传递的请求上下文标识 */
    public static final String FEIGN_REQUEST = "FEIGN_REQUEST";
    /** 远程调用成功时使用的事件标识 */
    public static final String FEIGN_SUCCESS = "FEIGN_SUCCESS";
    /** 远程调用失败时使用的事件标识 */
    public static final String FEIGN_FAILURE = "FEIGN_FAILURE";
    /** 每个 XLSX 工作表扣除表头后允许写入的数据行数 */
    public static final int SHEET_DATA_ROWS = 1_048_575;
    /** 单个 XLSX 单元格允许写入的 UTF-16 代码单元数 */
    public static final int CELL_TEXT_LIMIT = 32_767;

    /** 操作日志标题的最大字符数 */
    public static final int TITLE_MAX_LENGTH = 50;
    /** 日志上下文中保存调用链编号的键名 */
    public static final String TRACE_ID = "traceId";
    /** HTTP 请求传递调用链编号的头名称 */
    public static final String TRACE_HEADER = "X-Trace-Id";
    /** 进程内异步保存操作日志的模式 */
    public static final String ASYNC = "async";
    /** 通过 RocketMQ 投递操作日志的模式 */
    public static final String ROCKETMQ = "rocketmq";
}
