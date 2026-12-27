package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysRegisterDto;
import com.ruoyi.framework.web.service.SysRegisterService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号注册
 * 按系统注册开关和验证码配置创建账号。
 *
 * @author ruoyi
 */
@RestController
public class SysRegisterController {
    @Autowired
    private SysRegisterService registerService;

    /**
     * 注册账号
     * 系统须开放注册。验证码开启时，提交 /captchaImage 返回的 uuid 和图片答案。允许匿名访问。
     *
     * @param sysRegisterDto 新账号、密码及验证码信息
     * @return 注册结果，成功后需另行登录
     */
    @Anonymous
    @PostMapping("/register")
    public R<Void> register(@Valid @RequestBody SysRegisterDto sysRegisterDto) {
        registerService.register(sysRegisterDto);
        return R.ok();
    }
}
