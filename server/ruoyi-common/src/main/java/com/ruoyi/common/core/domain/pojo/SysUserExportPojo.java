package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 用户导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysUserExportPojo {
    /** 用户编号 */
    @ExcelProperty("用户序号")
    private String userId;

    /** 用户登录账号 */
    @ExcelProperty("登录名称")
    private String userName;

    /** 用户昵称 */
    @ExcelProperty("用户名称")
    private String nickName;

    /** 邮箱地址 */
    @ExcelProperty("用户邮箱")
    private String email;

    /** 手机号码 */
    @ExcelProperty("手机号码")
    private String phonenumber;

    /**
     * 用户性别的显示文本
     *
     * @see com.ruoyi.common.enums.UserSex
     */
    @ExcelProperty("用户性别")
    private String sex;

    /**
     * 账号状态的显示文本
     *
     * @see com.ruoyi.common.enums.UserStatus
     */
    @ExcelProperty("账号状态")
    private String status;

    /** 最近一次登录的 IP 地址 */
    @ExcelProperty("最后登录IP")
    private String loginIp;

    /** 最近一次登录时间 */
    @ExcelProperty("最后登录时间")
    @ColumnWidth(30)
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private Date loginDate;

    /** 部门名称 */
    @ExcelProperty("部门名称")
    private String deptName;

    /** 部门负责人 */
    @ExcelProperty("部门负责人")
    private String leader;
}
