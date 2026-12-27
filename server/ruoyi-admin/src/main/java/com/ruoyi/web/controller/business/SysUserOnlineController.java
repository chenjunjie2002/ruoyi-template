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
 * 在线会话
 * 查看在线用户并撤销指定会话。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/online")
public class SysUserOnlineController {
    @Autowired
    private ISysUserOnlineService userOnlineService;

    /**
     * 分页查询在线会话
     * 按账号、部门、IP 和时间等筛选，按登录时间倒序返回。需要 monitor:online:list 权限。
     *
     * @param sysUserOnlineListDto 会话筛选条件和分页参数
     * @return 在线会话及分页信息
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:list')")
    @PostMapping("/list")
    public PageRes<SysUserOnlineListVo> list(@Valid @RequestBody SysUserOnlineListDto sysUserOnlineListDto) {
        return PageRes.from(userOnlineService.selectOnlineSessions(sysUserOnlineListDto),
                SysUserOnlineConverter::sysUserOnlineToSysUserOnlineListVo);
    }

    /**
     * 强制退出指定会话
     * 删除指定会话的登录缓存，同一账号的其他会话不受影响。需要 monitor:online:forceLogout 权限。
     *
     * @param request 在线列表返回的会话编号
     * @return 会话撤销结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:online:forceLogout')")
    @Log(title = "在线用户", businessType = BusinessType.FORCE)
    @PostMapping("/remove")
    public R<Void> forceLogout(@Valid @RequestBody SysUserOnlineForceLogoutDto request) {
        userOnlineService.forceLogout(request.getTokenId());
        return R.ok();
    }
}
