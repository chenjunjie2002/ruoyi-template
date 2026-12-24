package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysOperLogConverter;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.dto.SysOperLogListDto;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import com.ruoyi.common.core.domain.vo.SysOperLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysOperLogListVo;
import com.ruoyi.common.core.domain.vo.SysOperLogTraceVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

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
    @Autowired
    private SysPermissionService permissionService;

    @PreAuthorize("@ss.hasPermi('monitor:operlog:list')")
    @GetMapping("/list")
    public TableDataInfo<SysOperLogListVo> list(SysOperLogListDto sysOperLogListDto) {
        SysOperLog filter = SysOperLogConverter.sysOperLogListDtoToSysOperLog(sysOperLogListDto);
        startPage();
        return getDataTable(operLogService.selectOperLogList(filter), SysOperLogConverter::sysOperLogToSysOperLogListVo);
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
        operLogService.exportOperLogs(response, sysOperLogExportDto);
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
        return getDataTable(permissionService.accessibleChanges(changeLogQueryDto));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/changes/options")
    public R<SysChangeOptionsVo> changeOptions() {
        return R.ok(changeLogService.changeOptions());
    }
}
