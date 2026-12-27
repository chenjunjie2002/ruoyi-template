package com.ruoyi.system.service.impl.facility;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.pojo.SysOperLogExportPojo;
import com.ruoyi.common.core.domain.pojo.SysOperLogPartPojo;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/** 校验操作日志，按 Excel 容量划分工作表和长文本。 */
@UtilityClass
public class SysOperLogServiceImplFacility {

    /**
     * 确认查询的操作日志仍存在。
     *
     * @param record 按编号查到的操作日志
     * @return 已确认存在的操作日志
     * @throws ServiceException 记录不存在
     */
    public SysOperLog requireRecord(SysOperLog record) {
        if (record == null) {
            throw new ServiceException("操作日志不存在");
        }
        return record;
    }

    /**
     * 根据数据行位置选择 Excel 汇总工作表，超过容量后启用下一张表。
     *
     * @param rowIndex 从零开始的数据行序号
     * @return 使用操作日志汇总表头的工作表配置
     */
    public WriteSheet summarySheet(long rowIndex) {
        long page = rowIndex / OperLogConstants.SHEET_DATA_ROWS;
        String name = page == 0 ? "操作日志" : "操作日志" + (page + 1);
        return EasyExcel.writerSheet(name).head(SysOperLogExportPojo.class).build();
    }

    /**
     * 按单元格容量逐段写入报文明细，保留完整的 UTF-16 代理对。每个字段的分段序号从 1 开始。
     *
     * @param writer Excel 写入器
     * @param detailRows 跨工作表累计的明细行数，每写一段递增
     * @param id 操作日志编号
     * @param field 报文字段名称
     * @param content 待分段文本，null 时跳过
     */
    public void writeParts(ExcelWriter writer, AtomicLong detailRows, String id, String field, String content) {
        if (content == null) {
            return;
        }
        int start = 0;
        int part = 1;
        do {
            int end = Math.min(content.length(), start + OperLogConstants.CELL_TEXT_LIMIT);
            if (end < content.length() && Character.isHighSurrogate(content.charAt(end - 1))) {
                end--;
            }
            long page = detailRows.getAndIncrement() / OperLogConstants.SHEET_DATA_ROWS + 1;
            WriteSheet sheet = EasyExcel.writerSheet("报文明细" + page).head(SysOperLogPartPojo.class).build();
            SysOperLogPartPojo row = new SysOperLogPartPojo(id, field, part++, content.substring(start, end));
            writer.write(List.of(row), sheet);
            start = end;
        } while (start < content.length());
    }
}
