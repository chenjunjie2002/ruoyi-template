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
 * 注册验证
 *
 * @author ruoyi
 */
@RestController
public class SysRegisterController {
    @Autowired
    private SysRegisterService registerService;

    @Anonymous
    @PostMapping("/register")
    public R<Void> register(@Valid @RequestBody SysRegisterDto sysRegisterDto) {
        registerService.register(sysRegisterDto);
        return R.ok();
    }
}
