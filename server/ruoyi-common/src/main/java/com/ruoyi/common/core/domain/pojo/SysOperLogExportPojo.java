package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/**
 * EasyExcel 使用标准 JavaBean 访问器，表格列与持久化字段独立。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysOperLogExportPojo {
    @ExcelProperty("操作序号")
    private String operId;

    @ExcelProperty("变更操作编号")
    private String changeEventId;

    @ExcelProperty("调用链编号")
    private String traceId;

    @ExcelProperty("实际父节点")
    private String parentOperId;

    @ExcelProperty("前序节点")
    private String previousOperId;

    @ExcelProperty("日志来源")
    private String logSource;

    @ExcelProperty("服务名称")
    private String serviceName;

    @ExcelProperty("HTTP 状态码")
    private Integer httpStatus;

    @ExcelProperty("业务返回码")
    private Integer businessCode;

    @ExcelProperty("清除类型")
    private String clearable;

    @ExcelProperty("操作模块")
    private String title;

    @ExcelProperty("业务类型")
    private String businessType;

    @ExcelProperty("请求方法")
    private String method;

    @ExcelProperty("请求方式")
    private String requestMethod;

    @ExcelProperty("操作类别")
    private String operatorType;

    @ExcelProperty("操作人员")
    private String operName;

    @ExcelProperty("部门名称")
    private String deptName;

    @ExcelProperty("操作地址")
    private String operIp;

    @ExcelProperty("操作地点")
    private String operLocation;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("操作时间")
    @ColumnWidth(30)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss.SSS")
    private Date operTime;

    @ExcelProperty("消耗时间")
    private String costTime;
}
