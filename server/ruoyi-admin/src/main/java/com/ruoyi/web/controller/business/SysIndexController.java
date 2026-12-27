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
 * 系统信息与解锁
 * 提供服务入口提示、后端版本探测和当前会话解锁。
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
     * 获取服务欢迎信息
     * 返回系统名称、版本和前端访问提示。允许匿名访问。
     *
     * @param request 空 JSON 对象 {}
     * @return 欢迎文本
     */
    @Anonymous
    @PostMapping("/")
    public R<String> index(@RequestBody SystemIndexDto request) {
        return R.ok(StringUtils.format("欢迎使用{}后台管理框架，当前版本：v{}，请通过前端地址访问。", ruoyiConfig.getName(), ruoyiConfig.getVersion()));
    }

    /**
     * 查询后端版本
     * 供客户端检测服务更新，响应禁止缓存。允许匿名访问。
     *
     * @param request 空 JSON 对象 {}
     * @param response 设置禁止缓存的响应头
     * @return 当前服务的版本标识
     */
    @Anonymous
    @PostMapping("/system/version")
    public R<SystemVersionVo> version(@RequestBody SystemVersionDto request, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        return R.ok(new SystemVersionVo(ruoyiConfig.resolveVersion(builds.getIfAvailable())));
    }

    /**
     * 解锁当前会话
     * 校验已登录用户的密码，登录失效时需要重新登录。需要登录。
     *
     * @param unlockScreenDto 当前账号的登录密码
     * @return 解锁结果
     */
    @PostMapping("/unlockscreen")
    public R<Void> unlockScreen(@Valid @RequestBody UnlockScreenDto unlockScreenDto) {
        loginService.unlock(unlockScreenDto);
        return R.ok(null, "解锁成功");
    }
}
