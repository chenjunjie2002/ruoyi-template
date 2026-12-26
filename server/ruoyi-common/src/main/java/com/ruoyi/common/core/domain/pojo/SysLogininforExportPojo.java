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
public class SysLogininforExportPojo {
    @ExcelProperty("序号")
    private String infoId;

    @ExcelProperty("用户账号")
    private String userName;

    @ExcelProperty("登录状态")
    private String status;

    @ExcelProperty("登录地址")
    private String ipaddr;

    @ExcelProperty("登录地点")
    private String loginLocation;

    @ExcelProperty("浏览器")
    private String browser;

    @ExcelProperty("操作系统")
    private String os;

    @ExcelProperty("提示消息")
    private String msg;

    @ExcelProperty("访问时间")
    @ColumnWidth(30)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date loginTime;
}
