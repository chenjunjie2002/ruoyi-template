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
 * 登录与会话
 * 管理登录令牌，读取当前用户的身份、权限和菜单。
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
     * 账号登录
     * 验证码开启时，先调用 /captchaImage，将答案和同一张图片的 uuid 一起提交。允许匿名访问。
     *
     * @param sysLoginDto 账号、密码及验证码信息
     * @return 登录令牌，后续请求通过 Authorization 请求头携带
     */
    @Anonymous
    @PostMapping("/login")
    public R<SysLoginVo> login(@Valid @RequestBody SysLoginDto sysLoginDto) {
        return R.ok(new SysLoginVo(loginService.login(sysLoginDto.getUsername(), sysLoginDto.getPassword(),
                sysLoginDto.getCode(), sysLoginDto.getUuid())));
    }

    /**
     * 退出登录
     * 撤销当前请求携带的令牌并记录退出事件。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 退出结果，msg 为退出提示
     */
    @PostMapping("/logout")
    public R<Void> logout(@RequestBody SysLogoutDto request) {
        return R.ok(null, loginService.logout());
    }

    /**
     * 获取当前用户信息
     * 刷新会话中的权限，并检查是否需要提醒用户修改密码。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 用户资料、角色标识、权限标识及密码提醒
     */
    @PostMapping("/getInfo")
    public R<SysLoginInfoVo> getInfo(@RequestBody SysLoginDetailDto request) {
        return R.ok(loginService.currentInfo());
    }

    /**
     * 获取当前用户路由
     * 按当前账号可访问的菜单构建前端路由树。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 包含子路由和显示配置的路由列表
     */
    @PostMapping("/getRouters")
    public R<List<RouterVo>> getRouters(@RequestBody SysRoutersDto request) {
        return R.ok(menuService.routers(SecurityUtils.getUserId()));
    }
}
