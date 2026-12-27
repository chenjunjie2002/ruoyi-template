package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysLogininforConverter;
import com.ruoyi.common.core.domain.dto.SysLogininforCleanDto;
import com.ruoyi.common.core.domain.dto.SysLogininforExportDto;
import com.ruoyi.common.core.domain.dto.SysLogininforListDto;
import com.ruoyi.common.core.domain.dto.SysLogininforRemoveDto;
import com.ruoyi.common.core.domain.dto.SysLogininforUnlockDto;
import com.ruoyi.common.core.domain.pojo.SysLogininforExportPojo;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import com.ruoyi.common.core.domain.vo.SysLogininforListVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.framework.web.service.SysPasswordService;
import com.ruoyi.system.service.ISysLogininforService;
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
 * 系统访问记录
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/logininfor")
public class SysLogininforController {
    @Autowired
    private ISysLogininforService logininforService;

    @Autowired
    private SysPasswordService passwordService;

    @PreAuthorize("@ss.hasPermi('monitor:logininfor:list')")
    @PostMapping("/list")
    public PageRes<SysLogininforListVo> list(@Valid @RequestBody SysLogininforListDto sysLogininforListDto) {
        SysLogininforQueryPojo logininfor = SysLogininforConverter.sysLogininforListDtoToSysLogininforQueryPojo(sysLogininforListDto);
        return PageRes.from(logininforService.selectLogininforList(logininfor, sysLogininforListDto.toPage()), SysLogininforConverter::sysLogininforToSysLogininforListVo);
    }

    @Log(title = "登录日志", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('monitor:logininfor:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysLogininforExportDto sysLogininforExportDto) throws IOException {
        SysLogininforQueryPojo logininfor = SysLogininforConverter.sysLogininforExportDtoToSysLogininforQueryPojo(sysLogininforExportDto);
        List<SysLogininforExportPojo> rows = logininforService.selectLogininforList(logininfor).stream()
                .map(SysLogininforConverter::sysLogininforToSysLogininforExportPojo).toList();
        FileUtils.writeExcel(response, "登录日志", SysLogininforExportPojo.class, rows);
    }

    @PreAuthorize("@ss.hasPermi('monitor:logininfor:remove')")
    @Log(title = "登录日志", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysLogininforRemoveDto request) {
        return R.changed(logininforService.deleteLogininforByIds(request.getInfoIds()));
    }

    @PreAuthorize("@ss.hasPermi('monitor:logininfor:remove')")
    @Log(title = "登录日志", businessType = BusinessType.CLEAN)
    @PostMapping("/clean")
    public R<Void> clean(@RequestBody SysLogininforCleanDto request) {
        logininforService.cleanLogininfor();
        return R.ok();
    }

    @PreAuthorize("@ss.hasPermi('monitor:logininfor:unlock')")
    @Log(title = "账户解锁", businessType = BusinessType.OTHER)
    @PostMapping("/unlock")
    public R<Void> unlock(@Valid @RequestBody SysLogininforUnlockDto request) {
        passwordService.clearLoginRecordCache(request.getUserName());
        return R.ok();
    }
}
