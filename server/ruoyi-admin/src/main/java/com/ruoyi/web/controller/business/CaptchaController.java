package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.CaptchaImageDto;
import com.ruoyi.common.core.domain.vo.CaptchaVo;
import com.ruoyi.framework.web.service.SysLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 验证码操作处理
 *
 * @author ruoyi
 */
@RestController
public class CaptchaController {
    @Autowired
    private SysLoginService loginService;

    /**
     * 生成验证码
     */
    @Anonymous
    @PostMapping("/captchaImage")
    public R<CaptchaVo> getCode(@RequestBody CaptchaImageDto request) {
        return R.ok(loginService.captcha());
    }
}
