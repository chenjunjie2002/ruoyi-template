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
 * 登录日志
 * 查询和清理登录记录，解除登录失败次数限制。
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

    /**
     * 分页查询登录日志
     * 按账号、登录地址、状态和时间等条件筛选，可按账号或登录时间排序。需要 monitor:logininfor:list 权限。
     *
     * @param sysLogininforListDto 登录记录筛选条件、排序方式和分页参数
     * @return 登录记录及分页信息
     */
    @PreAuthorize("@ss.hasPermi('monitor:logininfor:list')")
    @PostMapping("/list")
    public PageRes<SysLogininforListVo> list(@Valid @RequestBody SysLogininforListDto sysLogininforListDto) {
        SysLogininforQueryPojo logininfor = SysLogininforConverter.sysLogininforListDtoToSysLogininforQueryPojo(sysLogininforListDto);
        return PageRes.from(logininforService.selectLogininforList(logininfor, sysLogininforListDto.toPage()), SysLogininforConverter::sysLogininforToSysLogininforListVo);
    }

    /**
     * 导出登录日志
     * 沿用登录日志列表的筛选和排序条件，导出全部匹配记录。需要 monitor:logininfor:export 权限。
     *
     * @param response 输出登录日志 Excel 文件
     * @param sysLogininforExportDto 登录记录筛选及排序条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
    @Log(title = "登录日志", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('monitor:logininfor:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysLogininforExportDto sysLogininforExportDto) throws IOException {
        SysLogininforQueryPojo logininfor = SysLogininforConverter.sysLogininforExportDtoToSysLogininforQueryPojo(sysLogininforExportDto);
        List<SysLogininforExportPojo> rows = logininforService.selectLogininforList(logininfor).stream()
                .map(SysLogininforConverter::sysLogininforToSysLogininforExportPojo).toList();
        FileUtils.writeExcel(response, "登录日志", SysLogininforExportPojo.class, rows);
    }

    /**
     * 删除指定登录日志
     * 只删除所选编号对应的登录记录。需要 monitor:logininfor:remove 权限。
     *
     * @param request 登录日志编号列表
     * @return 登录日志删除结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:logininfor:remove')")
    @Log(title = "登录日志", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysLogininforRemoveDto request) {
        return R.changed(logininforService.deleteLogininforByIds(request.getInfoIds()));
    }

    /**
     * 清空登录日志
     * 清除全部登录记录，不受当前列表筛选条件限制。需要 monitor:logininfor:remove 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 登录日志清空结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:logininfor:remove')")
    @Log(title = "登录日志", businessType = BusinessType.CLEAN)
    @PostMapping("/clean")
    public R<Void> clean(@RequestBody SysLogininforCleanDto request) {
        logininforService.cleanLogininfor();
        return R.ok();
    }

    /**
     * 解除账号登录锁定
     * 清除该账号的密码错误计数，允许重新尝试登录。需要 monitor:logininfor:unlock 权限。
     *
     * @param request 需要解锁的用户账号
     * @return 登录锁定解除结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:logininfor:unlock')")
    @Log(title = "账户解锁", businessType = BusinessType.OTHER)
    @PostMapping("/unlock")
    public R<Void> unlock(@Valid @RequestBody SysLogininforUnlockDto request) {
        passwordService.clearLoginRecordCache(request.getUserName());
        return R.ok();
    }
}
