package com.ruoyi.common.core.domain.pojo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldNameConstants;

/** 操作日志导出时的长文本分段，每行记录一个字段的一段内容。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ColumnWidth(24)
public class SysOperLogPartPojo {
    /** 操作日志编号，也是调用链中的节点编号 */
    @ExcelProperty("日志编号")
    private String operId;

    /** 分段导出的日志字段名称 */
    @ExcelProperty("字段")
    private String field;

    /** 同一字段内的分段序号 */
    @ExcelProperty("分段序号")
    private Integer part;

    /** 当前分段的原始文本 */
    @ExcelProperty("内容")
    @ColumnWidth(100)
    private String content;
}
