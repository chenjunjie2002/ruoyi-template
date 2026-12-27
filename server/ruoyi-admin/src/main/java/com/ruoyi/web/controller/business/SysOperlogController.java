package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysOperLogConverter;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.dto.SysOperLogChangeOptionsDto;
import com.ruoyi.common.core.domain.dto.SysOperLogCleanDto;
import com.ruoyi.common.core.domain.dto.SysOperLogDetailDto;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.dto.SysOperLogListDto;
import com.ruoyi.common.core.domain.dto.SysOperLogRemoveDto;
import com.ruoyi.common.core.domain.dto.SysOperLogTraceDto;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.vo.SysChangeOptionsVo;
import com.ruoyi.common.core.domain.vo.SysOperLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysOperLogListVo;
import com.ruoyi.common.core.domain.vo.SysOperLogTraceVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

/**
 * 操作日志记录
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/operlog")
public class SysOperlogController {
    @Autowired
    private ISysOperLogService operLogService;

    @Autowired
    private ISysChangeLogService changeLogService;
    @Autowired
    private SysPermissionService permissionService;

    @PreAuthorize("@ss.hasPermi('monitor:operlog:list')")
    @PostMapping("/list")
    public PageRes<SysOperLogListVo> list(@Valid @RequestBody SysOperLogListDto sysOperLogListDto) {
        SysOperLogQueryPojo filter = SysOperLogConverter.sysOperLogListDtoToSysOperLogQueryPojo(sysOperLogListDto);
        return PageRes.from(operLogService.selectOperLogList(filter, sysOperLogListDto.toPage()), SysOperLogConverter::sysOperLogToSysOperLogListVo);
    }

    @PreAuthorize("@ss.hasPermi('monitor:operlog:query')")
    @PostMapping("/detail")
    public R<SysOperLogDetailVo> detail(@Valid @RequestBody SysOperLogDetailDto request) {
        return R.ok(SysOperLogConverter.sysOperLogToSysOperLogDetailVo(operLogService.selectOperLogById(request.getOperId())));
    }

    @PreAuthorize("@ss.hasPermi('monitor:operlog:query')")
    @PostMapping("/trace")
    public R<List<SysOperLogTraceVo>> trace(@Valid @RequestBody SysOperLogTraceDto request) {
        return R.ok(operLogService.selectTrace(request.getTraceId()).stream()
                .map(SysOperLogConverter::sysOperLogToSysOperLogTraceVo).toList());
    }

    @Log(title = "操作日志", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysOperLogExportDto sysOperLogExportDto) throws IOException {
        operLogService.exportOperLogs(response, sysOperLogExportDto);
    }

    @Log(title = "操作日志", businessType = BusinessType.DELETE)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @PostMapping("/remove")
    public R<Integer> remove(@Valid @RequestBody SysOperLogRemoveDto request) {
        return R.ok(operLogService.deleteOperLogByIds(request.getOperIds()));
    }

    @Log(title = "操作日志", businessType = BusinessType.CLEAN)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @PostMapping("/clean")
    public R<Integer> clean(@RequestBody SysOperLogCleanDto request) {
        return R.ok(operLogService.cleanOperLog());
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/changes")
    public PageRes<SysChangeLogVo> changes(@Valid @RequestBody SysChangeLogQueryDto changeLogQueryDto) {
        return permissionService.accessibleChanges(changeLogQueryDto);
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/changes/options")
    public R<SysChangeOptionsVo> changeOptions(@RequestBody SysOperLogChangeOptionsDto request) {
        return R.ok(changeLogService.changeOptions());
    }
}
