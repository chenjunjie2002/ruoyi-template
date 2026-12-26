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
public class SysPostExportPojo {
    @ExcelProperty("岗位序号")
    private String postId;

    @ExcelProperty("岗位编码")
    private String postCode;

    @ExcelProperty("岗位名称")
    private String postName;

    @ExcelProperty("岗位排序")
    private Integer postSort;

    @ExcelProperty("状态")
    private String status;
}
