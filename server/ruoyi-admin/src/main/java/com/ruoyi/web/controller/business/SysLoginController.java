package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysLoginDetailDto;
import com.ruoyi.common.core.domain.dto.SysLoginDto;
import com.ruoyi.common.core.domain.dto.SysLogoutDto;
import com.ruoyi.common.core.domain.dto.SysRoutersDto;
import com.ruoyi.common.core.domain.vo.RouterVo;
import com.ruoyi.common.core.domain.vo.SysLoginInfoVo;
import com.ruoyi.common.core.domain.vo.SysLoginVo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.service.SysLoginService;
import com.ruoyi.system.service.ISysMenuService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 登录验证
 *
 * @author ruoyi
 */
@RestController
public class SysLoginController {
    @Autowired
    private SysLoginService loginService;

    @Autowired
    private ISysMenuService menuService;

    /**
     * 登录方法
     *
     * @param sysLoginDto 登录信息
     * @return 结果
     */
    @Anonymous
    @PostMapping("/login")
    public R<SysLoginVo> login(@Valid @RequestBody SysLoginDto sysLoginDto) {
        return R.ok(new SysLoginVo(loginService.login(sysLoginDto.getUsername(), sysLoginDto.getPassword(),
                sysLoginDto.getCode(), sysLoginDto.getUuid())));
    }

    @PostMapping("/logout")
    public R<Void> logout(@RequestBody SysLogoutDto request) {
        return R.ok(null, loginService.logout());
    }

    /**
     * 获取用户信息
     *
     * @return 用户信息
     */
    @PostMapping("/getInfo")
    public R<SysLoginInfoVo> getInfo(@RequestBody SysLoginDetailDto request) {
        return R.ok(loginService.currentInfo());
    }

    /**
     * 获取路由信息
     *
     * @return 路由信息
     */
    @PostMapping("/getRouters")
    public R<List<RouterVo>> getRouters(@RequestBody SysRoutersDto request) {
        return R.ok(menuService.routers(SecurityUtils.getUserId()));
    }
}
