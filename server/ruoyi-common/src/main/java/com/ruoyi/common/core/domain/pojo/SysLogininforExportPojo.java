package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 登录日志导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysLogininforExportPojo {
    /** 登录日志编号 */
    @ExcelProperty("序号")
    private String infoId;

    /** 用户登录账号 */
    @ExcelProperty("用户账号")
    private String userName;

    /**
     * 登录结果的显示文本
     *
     * @see com.ruoyi.common.enums.LoginStatus
     */
    @ExcelProperty("登录状态")
    private String status;

    /** 登录 IP 地址 */
    @ExcelProperty("登录地址")
    private String ipaddr;

    /** 登录地点 */
    @ExcelProperty("登录地点")
    private String loginLocation;

    /** 浏览器名称及版本 */
    @ExcelProperty("浏览器")
    private String browser;

    /** 客户端操作系统 */
    @ExcelProperty("操作系统")
    private String os;

    /** 登录结果提示 */
    @ExcelProperty("提示消息")
    private String msg;

    /** 登录时间 */
    @ExcelProperty("访问时间")
    @ColumnWidth(30)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date loginTime;
}
