package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.SysRegisterDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.manager.AsyncManager;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 注册校验方法
 *
 * @author ruoyi
 */
@Component
public class SysRegisterService {
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private RedisCache redisCache;

    /**
     * 注册
     */
    public void register(SysRegisterDto sysRegisterDto) {
        if (!Boolean.TRUE.toString().equals(configService.selectConfigByKey(UserConstants.ACCOUNT_REGISTER))) {
            throw new ServiceException("当前系统没有开启注册功能！");
        }
        String username = sysRegisterDto.getUsername();
        String password = sysRegisterDto.getPassword();
        if (configService.selectCaptchaEnabled()) {
            validateCaptcha(username, sysRegisterDto.getCode(), sysRegisterDto.getUuid());
        }
        if (StringUtils.isEmpty(username)) {
            throw new ServiceException("用户名不能为空");
        }
        if (StringUtils.isEmpty(password)) {
            throw new ServiceException("用户密码不能为空");
        }
        if (username.length() < UserConstants.USERNAME_MIN_LENGTH || username.length() > UserConstants.USERNAME_MAX_LENGTH) {
            throw new ServiceException("账户长度必须在2到20个字符之间");
        }
        if (password.length() < UserConstants.PASSWORD_MIN_LENGTH || password.length() > UserConstants.PASSWORD_MAX_LENGTH) {
            throw new ServiceException("密码长度必须在5到20个字符之间");
        }
        SysUser user = SysUserConverter.sysRegisterDtoToSysUser(sysRegisterDto);
        if (!userService.checkUserNameUnique(user)) {
            throw new ServiceException("保存用户'" + username + "'失败，注册账号已存在");
        }
        if (!userService.registerUser(user)) {
            throw new ServiceException("注册失败,请联系系统管理人员");
        }
        AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.REGISTER, MessageUtils.message("user.register.success")));
    }

    /**
     * 校验验证码
     *
     * @param username 用户名
     * @param code     验证码
     * @param uuid     唯一标识
     * @return 结果
     */
    public void validateCaptcha(String username, String code, String uuid) {
        String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
        String captcha = redisCache.getCacheObject(verifyKey);
        redisCache.deleteObject(verifyKey);
        if (captcha == null) {
            throw new ServiceException(MessageUtils.message("user.jcaptcha.expire"));
        }
        if (!captcha.equalsIgnoreCase(code)) {
            throw new ServiceException(MessageUtils.message("user.jcaptcha.error"));
        }
    }
}
