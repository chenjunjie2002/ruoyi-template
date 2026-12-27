package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 操作日志导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysOperLogExportPojo {
    /** 操作日志编号，也是调用链中的节点编号 */
    @ExcelProperty("操作序号")
    private String operId;

    /** 关联的变更操作编号，可用于检索变更批次 */
    @ExcelProperty("变更操作编号")
    private String changeEventId;

    /** 同一次调用链共享的标识 */
    @ExcelProperty("调用链编号")
    private String traceId;

    /** 直接发起本次调用的父节点编号 */
    @ExcelProperty("实际父节点")
    private String parentOperId;

    /** 同一执行分支内的前序节点编号 */
    @ExcelProperty("前序节点")
    private String previousOperId;

    /**
     * 日志来源的显示文本
     *
     * @see com.ruoyi.common.enums.LogSource
     */
    @ExcelProperty("日志来源")
    private String logSource;

    /** 调用所涉及的服务名称 */
    @ExcelProperty("服务名称")
    private String serviceName;

    /** HTTP 响应状态码 */
    @ExcelProperty("HTTP 状态码")
    private Integer httpStatus;

    /**
     * 响应中的业务状态码
     *
     * @see com.ruoyi.common.enums.ErrorCodeEnums
     */
    @ExcelProperty("业务返回码")
    private Integer businessCode;

    /** 清除类型的显示文本 */
    @ExcelProperty("清除类型")
    private String clearable;

    /** 操作模块标题 */
    @ExcelProperty("操作模块")
    private String title;

    /**
     * 业务操作类型的显示文本
     *
     * @see com.ruoyi.common.enums.BusinessType
     */
    @ExcelProperty("业务类型")
    private String businessType;

    /** 被调用的 Java 方法 */
    @ExcelProperty("请求方法")
    private String method;

    /**
     * HTTP 请求方法
     *
     * @see com.ruoyi.common.enums.LogRequestMethod
     */
    @ExcelProperty("请求方式")
    private String requestMethod;

    /**
     * 操作人类别的显示文本
     *
     * @see com.ruoyi.common.enums.OperatorType
     */
    @ExcelProperty("操作类别")
    private String operatorType;

    /** 操作人账号 */
    @ExcelProperty("操作人员")
    private String operName;

    /** 部门名称 */
    @ExcelProperty("部门名称")
    private String deptName;

    /** 操作来源 IP 地址 */
    @ExcelProperty("操作地址")
    private String operIp;

    /** 操作 IP 所在地 */
    @ExcelProperty("操作地点")
    private String operLocation;

    /**
     * 操作状态，导出时成功显示为正常，失败显示为异常
     *
     * @see com.ruoyi.common.enums.BusinessStatus
     */
    @ExcelProperty("状态")
    private String status;

    /** 调用开始时间（yyyy-MM-dd HH:mm:ss.SSS） */
    @ExcelProperty("操作时间")
    @ColumnWidth(30)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss.SSS")
    private Date operTime;

    /** 包含毫秒单位的耗时文本 */
    @ExcelProperty("消耗时间")
    private String costTime;
}
