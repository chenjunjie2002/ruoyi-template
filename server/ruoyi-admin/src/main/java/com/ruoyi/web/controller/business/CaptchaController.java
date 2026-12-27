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
 * 图形验证码
 * 为登录和注册提供验证码开关、图片和校验标识。
 *
 * @author ruoyi
 */
@RestController
public class CaptchaController {
    @Autowired
    private SysLoginService loginService;

    /**
     * 获取图形验证码
     * 关闭验证码时只需读取开关。开启时图片与 uuid 配对使用，有效期为 2 分钟。允许匿名访问。
     *
     * @param request 空 JSON 对象 {}
     * @return 验证码开关及启用时生成的图片和标识
     */
    @Anonymous
    @PostMapping("/captchaImage")
    public R<CaptchaVo> getCode(@RequestBody CaptchaImageDto request) {
        return R.ok(loginService.captcha());
    }
}
