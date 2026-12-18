package com.ruoyi.web.controller.monitor;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysOperLogConverter;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.dto.SysOperLogListDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.vo.SysOperLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysOperLogListVo;
import com.ruoyi.common.core.domain.vo.SysOperLogTraceVo;
import com.ruoyi.common.core.page.PageDomain;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.core.page.TableSupport;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.framework.aspectj.DataScopeAspect;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 操作日志记录
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/operlog")
public class SysOperlogController extends BaseController {
    @Autowired
    private ISysOperLogService operLogService;

    @Autowired
    private ISysChangeLogService changeLogService;

    @PreAuthorize("@ss.hasPermi('monitor:operlog:list')")
    @GetMapping("/list")
    public TableDataInfo<SysOperLogListVo> list(SysOperLogListDto sysOperLogListDto) {
        startPage();
        List<SysOperLog> rows = operLogService.selectOperLogList(
                SysOperLogConverter.sysOperLogListDtoToSysOperLog(sysOperLogListDto));
        TableDataInfo<SysOperLogListVo> result = new TableDataInfo<>(
                rows.stream().map(SysOperLogConverter::sysOperLogToSysOperLogListVo).toList(),
                new PageInfo<>(rows).getTotal());
        result.setCode(R.SUCCESS);
        result.setMsg("查询成功");
        return result;
    }

    @PreAuthorize("@ss.hasPermi('monitor:operlog:query')")
    @GetMapping("/detail/{operId}")
    public R<SysOperLogDetailVo> detail(@PathVariable String operId) {
        return R.ok(SysOperLogConverter.sysOperLogToSysOperLogDetailVo(operLogService.selectOperLogById(operId)));
    }

    @PreAuthorize("@ss.hasPermi('monitor:operlog:query')")
    @GetMapping("/trace/{traceId}")
    public R<List<SysOperLogTraceVo>> trace(@PathVariable String traceId) {
        return R.ok(operLogService.selectTrace(traceId).stream()
                .map(SysOperLogConverter::sysOperLogToSysOperLogTraceVo).toList());
    }

    @Log(title = "操作日志", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysOperLogExportDto sysOperLogExportDto) throws IOException {
        SysOperLog filter = SysOperLogConverter.sysOperLogExportDtoToSysOperLog(sysOperLogExportDto);
        try (SXSSFWorkbook workbook = new SXSSFWorkbook()) {
            workbook.setCompressTempFiles(true);
            List<SysOperLog> summaries = new ArrayList<>();
            ExcelUtil<SysOperLog> summary = new ExcelUtil<>(SysOperLog.class);
            summary.initWithWorkbook(workbook, summaries, "操作日志", null);
            operLogService.exportOperLogs(filter, row -> {
                SysOperLog entry = row.getResultObject();
                String id = entry.getOperId();
                writeParts(workbook, id, "请求地址", entry.getOperUrl());
                writeParts(workbook, id, "请求参数", entry.getOperParam());
                writeParts(workbook, id, "请求头", entry.getRequestHeaders());
                writeParts(workbook, id, "请求体", entry.getRequestBody());
                writeParts(workbook, id, "响应头", entry.getResponseHeaders());
                writeParts(workbook, id, "响应体", entry.getJsonResult());
                writeParts(workbook, id, "错误消息", entry.getErrorMsg());
                entry.setOperUrl(null);
                entry.setOperParam(null);
                entry.setRequestHeaders(null);
                entry.setRequestBody(null);
                entry.setResponseHeaders(null);
                entry.setJsonResult(null);
                entry.setErrorMsg(null);
                summaries.add(entry);
            });
            summary.writeSheet();
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=operlog.xlsx");
            workbook.write(response.getOutputStream());
        }
    }

    private void writeParts(SXSSFWorkbook workbook, String id, String field, String content) {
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

    @Log(title = "操作日志", businessType = BusinessType.DELETE)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @DeleteMapping("/{operIds}")
    public R<Integer> remove(@PathVariable String[] operIds) {
        return R.ok(operLogService.deleteOperLogByIds(operIds));
    }

    @Log(title = "操作日志", businessType = BusinessType.CLEAN)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @DeleteMapping("/clean")
    public R<Integer> clean() {
        return R.ok(operLogService.cleanOperLog());
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/changes")
    public TableDataInfo<SysChangeLogVo> changes(@Validated SysChangeLogQueryDto changeLogQueryDto) {
        // 实时核验账号和权限后再启动分页，避免 PageHelper 分页的是权限查询。
        LoginUser viewer = changeLogService.currentViewer();
        String userScope = changeScope(viewer, USER_QUERY, "u", "u");
        String roleScope = changeScope(viewer, ROLE_QUERY, "", "r");
        String deptScope = changeScope(viewer, DEPT_QUERY, "", "d");
        PageDomain page = TableSupport.buildPageRequest();
        try {
            PageHelper.startPage(Math.max(1, page.getPageNum()), Math.min(100, Math.max(1, page.getPageSize())));
            return getDataTable(changeLogService.selectChanges(changeLogQueryDto, viewer, userScope, roleScope, deptScope));
        } finally {
            clearPage();
        }
    }

    private String changeScope(LoginUser viewer, String permission, String userAlias, String deptAlias) {
        if (viewer.getUser().isAdmin()) {
            return "";
        }
        if (!viewer.getPermissions().contains(permission)) {
            return null;
        }
        return DataScopeAspect.dataScopeSql(viewer.getUser(), userAlias, deptAlias,
                SysUser.COL_USER_ID, SysUser.COL_DEPT_ID, permission);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/changes/options")
    public R<Map<String, Map<String, String>>> changeOptions() {
        LoginUser viewer = changeLogService.currentViewer();
        Map<String, String> objects = changeLogService.visibleObjects(viewer);
        Map<String, String> sources = new LinkedHashMap<>();
        SOURCES.forEach((source, label) -> {
            if (objects.containsKey(source)) {
                sources.put(source, label);
            }
        });
        return R.ok(Map.of("sources", sources, "actions", ACTIONS, "fields", FIELDS,
                "objects", objects));
    }
}
