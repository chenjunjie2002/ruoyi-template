package com.ruoyi.common.constant;

/**
 * 操作日志的来源、投递方式及调用链标识。
 */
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
    /**
     * XLSX 每张表扣除一行表头后的容量，及单个单元格最多可写的 UTF-16 长度。
     */
    public static final int SHEET_DATA_ROWS = 1_048_575;
    public static final int CELL_TEXT_LIMIT = 32_767;

    public static final int TITLE_MAX_LENGTH = 50;
    public static final String TRACE_ID = "traceId";
    public static final String TRACE_HEADER = "X-Trace-Id";
    public static final String ASYNC = "async";
    public static final String ROCKETMQ = "rocketmq";
}
