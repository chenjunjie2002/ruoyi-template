package com.ruoyi.system.service.impl.facility;

import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysOperLogServiceImplFacility {

    public SysOperLog requireRecord(SysOperLog record) {
        if (record == null) {
            throw new ServiceException("操作日志不存在");
        }
        return record;
    }

    public void writeParts(SXSSFWorkbook workbook, String id, String field, String content) {
        if (content == null) {
            return;
        }
        int offset = 0;
        int part = 1;
        do {
            Sheet sheet = workbook.getSheetAt(workbook.getNumberOfSheets() - 1);
            if (workbook.getNumberOfSheets() == 1
                    || sheet.getLastRowNum() >= SpreadsheetVersion.EXCEL2007.getLastRowIndex()) {
                sheet = workbook.createSheet("报文明细" + workbook.getNumberOfSheets());
                Row header = sheet.createRow(0);
                String[] titles = {"日志编号", "字段", "分段序号", "内容"};
                for (int i = 0; i < titles.length; i++) {
                    header.createCell(i).setCellValue(titles[i]);
                    sheet.setColumnWidth(i, (i == 3 ? 100 : 24) * 256);
                }
            }
            int end = Math.min(content.length(), offset + SpreadsheetVersion.EXCEL2007.getMaxTextLength());
            if (end < content.length() && Character.isHighSurrogate(content.charAt(end - 1))) {
                end--;
            }
            Row row = sheet.createRow(sheet.getLastRowNum() + 1);
            row.createCell(0, CellType.STRING).setCellValue(id);
            row.createCell(1, CellType.STRING).setCellValue(field);
            row.createCell(2).setCellValue(part++);
            row.createCell(3, CellType.STRING).setCellValue(content.substring(offset, end));
            offset = end;
        } while (offset < content.length());
    }
}
