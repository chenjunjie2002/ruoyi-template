package com.ruoyi.quartz.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysJobLogConverter;
import com.ruoyi.common.core.domain.dto.SysJobLogExportDto;
import com.ruoyi.common.core.domain.dto.SysJobLogListDto;
import com.ruoyi.common.core.domain.entity.SysJobLog;
import com.ruoyi.common.core.domain.vo.SysJobLogDetailVo;
import com.ruoyi.common.core.domain.vo.SysJobLogListVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.quartz.service.ISysJobLogService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 调度日志操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/jobLog")
public class SysJobLogController extends BaseController {
    @Autowired
    private ISysJobLogService jobLogService;

    /**
     * 查询定时任务调度日志列表
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:list')")
    @GetMapping("/list")
    public TableDataInfo<SysJobLogListVo> list(SysJobLogListDto sysJobLogListDto) {
        SysJobLog sysJobLog = SysJobLogConverter.sysJobLogListDtoToSysJobLog(sysJobLogListDto);
        startPage();
        return getDataTable(jobLogService.selectJobLogList(sysJobLog), SysJobLogConverter::sysJobLogToSysJobLogListVo);
    }

    /**
     * 导出定时任务调度日志列表
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:export')")
    @Log(title = "任务调度日志", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysJobLogExportDto sysJobLogExportDto) {
        SysJobLog sysJobLog = SysJobLogConverter.sysJobLogExportDtoToSysJobLog(sysJobLogExportDto);
        List<SysJobLog> list = jobLogService.selectJobLogList(sysJobLog);
        ExcelUtil<SysJobLog> util = new ExcelUtil<SysJobLog>(SysJobLog.class);
        util.exportExcel(response, list, "调度日志");
    }

    /**
     * 根据调度编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:query')")
    @GetMapping(value = "/{jobLogId}")
    public R<SysJobLogDetailVo> getInfo(@PathVariable Long jobLogId) {
        return R.ok(SysJobLogConverter.sysJobLogToSysJobLogDetailVo(jobLogService.selectJobLogById(jobLogId)));
    }


    /**
     * 删除定时任务调度日志
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:remove')")
    @Log(title = "定时任务调度日志", businessType = BusinessType.DELETE)
    @DeleteMapping("/{jobLogIds}")
    public R<Void> remove(@PathVariable Long[] jobLogIds) {
        return toResult(jobLogService.deleteJobLogByIds(jobLogIds));
    }

    /**
     * 清空定时任务调度日志
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:remove')")
    @Log(title = "调度日志", businessType = BusinessType.CLEAN)
    @DeleteMapping("/clean")
    public R<Void> clean() {
        jobLogService.cleanJobLog();
        return R.ok();
    }
}
