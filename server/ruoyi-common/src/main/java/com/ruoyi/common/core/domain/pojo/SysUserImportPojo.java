package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 用户导入表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysUserImportPojo {
    /** 部门编号 */
    @ExcelProperty("部门编号")
    private String deptId;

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
     * 用户性别，填写男、女或未知
     *
     * @see com.ruoyi.common.enums.UserSex
     */
    @ExcelProperty("用户性别")
    private String sex;

    /**
     * 账号状态，填写正常或停用
     *
     * @see com.ruoyi.common.enums.UserStatus
     */
    @ExcelProperty("账号状态")
    private String status;
}
