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
public class SysRoleExportPojo {
    @ExcelProperty("角色序号")
    private String roleId;

    @ExcelProperty("角色名称")
    private String roleName;

    @ExcelProperty("角色权限")
    private String roleKey;

    @ExcelProperty("角色排序")
    private Integer roleSort;

    @ExcelProperty("数据范围")
    private String dataScope;

    @ExcelProperty("角色状态")
    private String status;
}
