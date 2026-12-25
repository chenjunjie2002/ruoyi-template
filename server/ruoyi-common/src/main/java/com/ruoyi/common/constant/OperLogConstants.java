package com.ruoyi.common.constant;

/** 操作日志的来源、投递方式及调用链标识。 */
public final class OperLogConstants {
    private OperLogConstants() {
    }

    public static final String CONTROLLER = "CONTROLLER";
    public static final String FEIGN = "FEIGN";
    public static final String XXL_JOB = "XXL_JOB";
    public static final String JOB_OPERATOR = "XXL-JOB";
    public static final String FEIGN_REQUEST = "FEIGN_REQUEST";
    public static final String FEIGN_SUCCESS = "FEIGN_SUCCESS";
    public static final String FEIGN_FAILURE = "FEIGN_FAILURE";
    public static final int TITLE_MAX_LENGTH = 50;
    public static final String TRACE_ID = "traceId";
    public static final String TRACE_HEADER = "X-Trace-Id";
    public static final String ASYNC = "async";
    public static final String ROCKETMQ = "rocketmq";
}
