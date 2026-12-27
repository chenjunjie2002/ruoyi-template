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

@UtilityClass
public class SysOperLogServiceImplFacility {

    public SysOperLog requireRecord(SysOperLog record) {
        if (record == null) {
            throw new ServiceException("操作日志不存在");
        }
        return record;
    }

    public WriteSheet summarySheet(long rowIndex) {
        long page = rowIndex / OperLogConstants.SHEET_DATA_ROWS;
        String name = page == 0 ? "操作日志" : "操作日志" + (page + 1);
        return EasyExcel.writerSheet(name).head(SysOperLogExportPojo.class).build();
    }

    /** 逐段写入明细，分段不能切断代理对，每个字段的分段序号从 1 开始。 */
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
