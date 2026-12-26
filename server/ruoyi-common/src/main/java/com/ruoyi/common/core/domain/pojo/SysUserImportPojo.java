package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/**
 * EasyExcel 使用标准 JavaBean 访问器，表格列与持久化字段独立。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysUserImportPojo {
    @ExcelProperty("部门编号")
    private String deptId;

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
}
