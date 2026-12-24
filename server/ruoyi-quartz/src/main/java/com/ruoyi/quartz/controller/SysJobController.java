package com.ruoyi.quartz.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysJobConverter;
import com.ruoyi.common.core.domain.dto.SysJobCreateDto;
import com.ruoyi.common.core.domain.dto.SysJobEditDto;
import com.ruoyi.common.core.domain.dto.SysJobExportDto;
import com.ruoyi.common.core.domain.dto.SysJobListDto;
import com.ruoyi.common.core.domain.dto.SysJobRunDto;
import com.ruoyi.common.core.domain.dto.SysJobStatusDto;
import com.ruoyi.common.core.domain.entity.SysJob;
import com.ruoyi.common.core.domain.vo.SysJobDetailVo;
import com.ruoyi.common.core.domain.vo.SysJobListVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.quartz.service.ISysJobService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 调度任务信息操作处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/job")
public class SysJobController extends BaseController {
    @Autowired
    private ISysJobService jobService;

    /**
     * 查询定时任务列表
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:list')")
    @GetMapping("/list")
    public TableDataInfo<SysJobListVo> list(SysJobListDto sysJobListDto) {
        SysJob sysJob = SysJobConverter.sysJobListDtoToSysJob(sysJobListDto);
        startPage();
        return getDataTable(jobService.selectJobList(sysJob), SysJobConverter::sysJobToSysJobListVo);
    }

    /**
     * 导出定时任务列表
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:export')")
    @Log(title = "定时任务", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysJobExportDto sysJobExportDto) {
        SysJob sysJob = SysJobConverter.sysJobExportDtoToSysJob(sysJobExportDto);
        List<SysJob> list = jobService.selectJobList(sysJob);
        ExcelUtil<SysJob> util = new ExcelUtil<SysJob>(SysJob.class);
        util.exportExcel(response, list, "定时任务");
    }

    /**
     * 获取定时任务详细信息
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:query')")
    @GetMapping(value = "/{jobId}")
    public R<SysJobDetailVo> getInfo(@PathVariable("jobId") Long jobId) {
        return R.ok(SysJobConverter.sysJobToSysJobDetailVo(jobService.selectJobById(jobId)));
    }

    /**
     * 新增定时任务
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:add')")
    @Log(title = "定时任务", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysJobCreateDto sysJobCreateDto) throws SchedulerException {
        return toResult(jobService.insertJob(SysJobConverter.sysJobCreateDtoToSysJob(sysJobCreateDto)));
    }

    /**
     * 修改定时任务
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:edit')")
    @Log(title = "定时任务", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysJobEditDto sysJobEditDto) throws SchedulerException {
        return toResult(jobService.updateJob(SysJobConverter.sysJobEditDtoToSysJob(sysJobEditDto)));
    }

    /**
     * 定时任务状态修改
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:changeStatus')")
    @Log(title = "定时任务", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public R<Void> changeStatus(@Valid @RequestBody SysJobStatusDto sysJobStatusDto) throws SchedulerException {
        return toResult(jobService.changeStatus(SysJobConverter.sysJobStatusDtoToSysJob(sysJobStatusDto)));
    }

    /**
     * 定时任务立即执行一次
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:changeStatus')")
    @Log(title = "定时任务", businessType = BusinessType.UPDATE)
    @PutMapping("/run")
    public R<Void> run(@Valid @RequestBody SysJobRunDto sysJobRunDto) throws SchedulerException {
        jobService.run(SysJobConverter.sysJobRunDtoToSysJob(sysJobRunDto));
        return R.ok();
    }

    /**
     * 删除定时任务
     */
    @PreAuthorize("@ss.hasPermi('monitor:job:remove')")
    @Log(title = "定时任务", businessType = BusinessType.DELETE)
    @DeleteMapping("/{jobIds}")
    public R<Void> remove(@PathVariable Long[] jobIds) throws SchedulerException {
        jobService.deleteJobByIds(jobIds);
        return R.ok();
    }
}
