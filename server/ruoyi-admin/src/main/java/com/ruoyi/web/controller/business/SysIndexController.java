package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SystemIndexDto;
import com.ruoyi.common.core.domain.dto.SystemVersionDto;
import com.ruoyi.common.core.domain.dto.UnlockScreenDto;
import com.ruoyi.common.core.domain.vo.SystemVersionVo;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.service.SysLoginService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页
 *
 * @author ruoyi
 */
@RestController
public class SysIndexController {
    /**
     * 系统基础配置
     */
    @Autowired
    private RuoYiConfig ruoyiConfig;

    @Autowired
    private SysLoginService loginService;

    @Autowired
    private ObjectProvider<BuildProperties> builds;

    /**
     * 访问首页，提示语
     */
    @Anonymous
    @PostMapping("/")
    public R<String> index(@RequestBody SystemIndexDto request) {
        return R.ok(StringUtils.format("欢迎使用{}后台管理框架，当前版本：v{}，请通过前端地址访问。", ruoyiConfig.getName(), ruoyiConfig.getVersion()));
    }

    @Anonymous
    @PostMapping("/system/version")
    public R<SystemVersionVo> version(@RequestBody SystemVersionDto request, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return R.ok(new SystemVersionVo(ruoyiConfig.resolveVersion(builds.getIfAvailable())));
    }

    /**
     * 解锁屏幕
     */
    @PostMapping("/unlockscreen")
    public R<Void> unlockScreen(@Valid @RequestBody UnlockScreenDto unlockScreenDto) {
        loginService.unlock(unlockScreenDto);
        return R.ok(null, "解锁成功");
    }
}
