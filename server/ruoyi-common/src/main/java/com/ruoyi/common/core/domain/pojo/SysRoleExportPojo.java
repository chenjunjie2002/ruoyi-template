package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 角色导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysRoleExportPojo {
    /** 角色编号 */
    @ExcelProperty("角色序号")
    private String roleId;

    /** 角色名称 */
    @ExcelProperty("角色名称")
    private String roleName;

    /** 角色权限字符 */
    @ExcelProperty("角色权限")
    private String roleKey;

    /** 角色显示顺序，值越小越靠前 */
    @ExcelProperty("角色排序")
    private Integer roleSort;

    /**
     * 角色数据范围的显示文本
     *
     * @see com.ruoyi.common.enums.DataScopeType
     */
    @ExcelProperty("数据范围")
    private String dataScope;

    /**
     * 角色状态的显示文本
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @ExcelProperty("角色状态")
    private String status;
}
