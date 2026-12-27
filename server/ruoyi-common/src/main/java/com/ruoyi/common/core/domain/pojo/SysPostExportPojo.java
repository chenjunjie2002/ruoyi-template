package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 岗位导出表格中的一行，使用标准 JavaBean 访问器供 EasyExcel 读写。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysPostExportPojo {
    /** 岗位编号 */
    @ExcelProperty("岗位序号")
    private String postId;

    /** 岗位编码 */
    @ExcelProperty("岗位编码")
    private String postCode;

    /** 岗位名称 */
    @ExcelProperty("岗位名称")
    private String postName;

    /** 岗位显示顺序，值越小越靠前 */
    @ExcelProperty("岗位排序")
    private Integer postSort;

    /**
     * 岗位状态的显示文本
     *
     * @see com.ruoyi.common.enums.EnableStatus
     */
    @ExcelProperty("状态")
    private String status;
}
