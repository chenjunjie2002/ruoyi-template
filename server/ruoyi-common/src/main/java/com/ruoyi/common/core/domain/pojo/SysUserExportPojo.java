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
public class SysUserExportPojo {
    @ExcelProperty("用户序号")
    private String userId;

    @ExcelProperty("登录名称")
    private String userName;

    @ExcelProperty("用户名称")
    private String nickName;

    @ExcelProperty("用户邮箱")
    private String email;

    @ExcelProperty("手机号码")
    private String phonenumber;

    @ExcelProperty("用户性别")
    private String sex;

    @ExcelProperty("账号状态")
    private String status;

    @ExcelProperty("最后登录IP")
    private String loginIp;

    @ExcelProperty("最后登录时间")
    @ColumnWidth(30)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date loginDate;

    @ExcelProperty("部门名称")
    private String deptName;

    @ExcelProperty("部门负责人")
    private String leader;
}
