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
 * 操作日志与变更审计
 * 查询操作详情、调用链和字段变更，管理允许清除的操作日志。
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

    /**
     * 分页查询操作日志
     * 支持按调用链、日志来源、业务类型、执行状态和耗时等条件筛选。需要 monitor:operlog:list 权限。
     *
     * @param sysOperLogListDto 操作筛选条件、排序方式和分页参数
     * @return 操作日志摘要及分页信息
     */
    @PreAuthorize("@ss.hasPermi('monitor:operlog:list')")
    @PostMapping("/list")
    public PageRes<SysOperLogListVo> list(@Valid @RequestBody SysOperLogListDto sysOperLogListDto) {
        SysOperLogQueryPojo filter = SysOperLogConverter.sysOperLogListDtoToSysOperLogQueryPojo(sysOperLogListDto);
        return PageRes.from(operLogService.selectOperLogList(filter, sysOperLogListDto.toPage()), SysOperLogConverter::sysOperLogToSysOperLogListVo);
    }

    /**
     * 获取操作日志详情
     * 按操作编号读取该次调用的请求、响应和异常信息。需要 monitor:operlog:query 权限。
     *
     * @param request 操作编号
     * @return 操作日志详情
     */
    @PreAuthorize("@ss.hasPermi('monitor:operlog:query')")
    @PostMapping("/detail")
    public R<SysOperLogDetailVo> detail(@Valid @RequestBody SysOperLogDetailDto request) {
        return R.ok(SysOperLogConverter.sysOperLogToSysOperLogDetailVo(operLogService.selectOperLogById(request.getOperId())));
    }

    /**
     * 查询调用链
     * 按操作时间和编号升序列出同一链路的节点，通过父操作和前序操作编号还原调用关系。
     * 需要 monitor:operlog:query 权限。
     *
     * @param request 调用链标识
     * @return 调用链节点列表
     */
    @PreAuthorize("@ss.hasPermi('monitor:operlog:query')")
    @PostMapping("/trace")
    public R<List<SysOperLogTraceVo>> trace(@Valid @RequestBody SysOperLogTraceDto request) {
        return R.ok(operLogService.selectTrace(request.getTraceId()).stream()
                .map(SysOperLogConverter::sysOperLogToSysOperLogTraceVo).toList());
    }

    /**
     * 导出操作日志
     * 按列表条件导出匹配的操作记录和请求、响应等详情。需要 monitor:operlog:export 权限。
     *
     * @param response 输出操作日志 Excel 文件
     * @param sysOperLogExportDto 操作筛选及排序条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
    @Log(title = "操作日志", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysOperLogExportDto sysOperLogExportDto) throws IOException {
        operLogService.exportOperLogs(response, sysOperLogExportDto);
    }

    /**
     * 删除指定操作日志
     * 只删除所选记录中 clearable 为 true 的日志。需要 monitor:operlog:remove 权限。
     *
     * @param request 操作编号列表
     * @return 实际删除的记录数
     */
    @Log(title = "操作日志", businessType = BusinessType.DELETE)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @PostMapping("/remove")
    public R<Integer> remove(@Valid @RequestBody SysOperLogRemoveDto request) {
        return R.ok(operLogService.deleteOperLogByIds(request.getOperIds()));
    }

    /**
     * 清理全部可删除的操作日志
     * 清除所有允许清理的记录，保留受保护的日志。需要 monitor:operlog:remove 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 实际删除的记录数
     */
    @Log(title = "操作日志", businessType = BusinessType.CLEAN)
    @PreAuthorize("@ss.hasPermi('monitor:operlog:remove')")
    @PostMapping("/clean")
    public R<Integer> clean(@RequestBody SysOperLogCleanDto request) {
        return R.ok(operLogService.cleanOperLog());
    }

    /**
     * 分页查询变更记录
     * 按业务权限和数据范围过滤，每页最多 100 条。按记录编号查询时须同时指定对象类型。需要登录。
     *
     * @param changeLogQueryDto 变更对象、操作人、事件或字段等筛选条件及分页参数
     * @return 可见的变更记录及分页信息，敏感字段按权限脱敏
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/changes")
    public PageRes<SysChangeLogVo> changes(@Valid @RequestBody SysChangeLogQueryDto changeLogQueryDto) {
        return permissionService.accessibleChanges(changeLogQueryDto);
    }

    /**
     * 获取变更查询选项
     * 根据当前账号的查询权限生成可选的发起功能和业务对象。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 发起功能、变更动作、字段和对象类型选项
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/changes/options")
    public R<SysChangeOptionsVo> changeOptions(@RequestBody SysOperLogChangeOptionsDto request) {
        return R.ok(changeLogService.changeOptions());
    }
}
