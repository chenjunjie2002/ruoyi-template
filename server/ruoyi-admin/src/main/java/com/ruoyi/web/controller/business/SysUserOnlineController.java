package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysUserOnlineConverter;
import com.ruoyi.common.core.domain.dto.SysUserOnlineForceLogoutDto;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.vo.SysUserOnlineListVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysUserOnlineService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 在线用户监控
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController {
    @Autowired
    private ISysUserOnlineService userOnlineService;

    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @PostMapping("/list")
    public PageRes<SysUserOnlineListVo> list(@Valid @RequestBody SysUserOnlineListDto sysUserOnlineListDto) {
        return PageRes.from(userOnlineService.selectOnlineSessions(sysUserOnlineListDto),
                SysUserOnlineConverter::sysUserOnlineToSysUserOnlineListVo);
    }

    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    @PostMapping("/remove")
    public R<Void> forceLogout(@Valid @RequestBody SysUserOnlineForceLogoutDto request) {
        userOnlineService.forceLogout(request.getTokenId());
        return R.ok();
    }
}
