package com.ruoyi.framework.web.service;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.IdUtil;
import com.google.code.kaptcha.Producer;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.UnlockScreenDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.vo.CaptchaVo;
import com.ruoyi.common.core.domain.vo.SysLoginInfoVo;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.framework.manager.AsyncManager;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import com.ruoyi.framework.security.context.AuthenticationContextHolder;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysUserService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

/**
 * 登录校验方法
 *
 * @author ruoyi
 */
@Component
public class SysLoginService {
    /** 签发和管理登录会话令牌的服务。 */
    @Autowired
    private TokenService tokenService;

    /** 校验账号及密码的认证管理器。 */
    @Resource
    private AuthenticationManager authenticationManager;

    /** 存储及消费验证码答案的缓存服务。 */
    @Autowired
    private RedisCache redisCache;

    /** 查询和维护系统用户信息的服务。 */
    @Autowired
    private ISysUserService userService;

    /** 读取验证码等系统开关的参数服务。 */
    @Autowired
    private ISysConfigService configService;

    /** 加载并刷新登录用户权限的服务。 */
    @Autowired
    private SysPermissionService permissionService;

    /** 生成字符验证码的组件。 */
    @Resource(name = "captchaProducer")
    private Producer captchaProducer;

    /** 生成算术验证码的组件。 */
    @Resource(name = "captchaProducerMath")
    private Producer captchaProducerMath;

    /**
     * 完成前置校验和身份认证，记录登录信息并签发访问令牌。
     *
     * @param username 登录账号
     * @param password 登录密码
     * @param code 图形验证码
     * @param uuid 验证码缓存标识
     * @return 本次登录的访问令牌
     */
    public String login(String username, String password, String code, String uuid) {
        // 验证码校验
        validateCaptcha(username, code, uuid);
        // 登录前置校验
        loginPreCheck(username, password);
        // 用户验证
        Authentication authentication = null;
        try {
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(username, password);
            AuthenticationContextHolder.setContext(authenticationToken);
            // 该方法会去调用UserDetailsServiceImpl.loadUserByUsername
            authentication = authenticationManager.authenticate(authenticationToken);
        } catch (Exception e) {
            if (e instanceof BadCredentialsException) {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
                throw new ServiceException(MessageUtils.message("user.password.not.match"));
            } else {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, e.getMessage()));
                throw new ServiceException(e.getMessage());
            }
        } finally {
            AuthenticationContextHolder.clearContext();
        }
        AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_SUCCESS, MessageUtils.message("user.login.success")));
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        recordLoginInfo(loginUser.getUserId());
        // 生成token
        return tokenService.createToken(loginUser);
    }

    /**
     * 启用验证码时读取并消费缓存答案，校验用户输入。
     *
     * @param username 用于记录校验失败日志的账号
     * @param code 用户输入的验证码
     * @param uuid 本次验证码的缓存标识
     */
    public void validateCaptcha(String username, String code, String uuid) {
        boolean captchaEnabled = configService.selectCaptchaEnabled();
        if (captchaEnabled) {
            String verifyKey = CacheConstants.CAPTCHA_CODE_KEY + StringUtils.nvl(uuid, "");
            String captcha = redisCache.getCacheObject(verifyKey);
            if (captcha == null) {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.expire")));
                throw new ServiceException(MessageUtils.message("user.jcaptcha.expire"));
            }
            redisCache.deleteObject(verifyKey);
            if (!captcha.equalsIgnoreCase(code)) {
                AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.error")));
                throw new ServiceException(MessageUtils.message("user.jcaptcha.error"));
            }
        }
    }

    /**
     * 在身份认证前校验账号、密码和来源 IP。
     *
     * @param username 登录账号
     * @param password 登录密码
     */
    public void loginPreCheck(String username, String password) {
        // 用户名或密码为空 错误
        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password)) {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("not.null")));
            throw new ServiceException(MessageUtils.message("user.not.exists"));
        }
        // 密码如果不在指定范围内 错误
        if (password.length() < UserConstants.PASSWORD_MIN_LENGTH
                || password.length() > UserConstants.PASSWORD_MAX_LENGTH) {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
            throw new ServiceException(MessageUtils.message("user.password.not.match"));
        }
        // 用户名不在指定范围内 错误
        if (username.length() < UserConstants.USERNAME_MIN_LENGTH
                || username.length() > UserConstants.USERNAME_MAX_LENGTH) {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("user.password.not.match")));
            throw new ServiceException(MessageUtils.message("user.password.not.match"));
        }
        // IP黑名单校验
        String blackStr = configService.selectConfigByKey("sys.login.blackIPList");
        if (IpUtils.isMatchedIp(blackStr, IpUtils.getIpAddr())) {
            AsyncManager.me().execute(AsyncFactory.recordLogininfor(username, Constants.LOGIN_FAIL, MessageUtils.message("login.blocked")));
            throw new ServiceException(MessageUtils.message("login.blocked"));
        }
    }

    /**
     * 更新用户最近一次登录的时间和 IP 地址。
     *
     * @param userId 登录用户标识
     */
    public void recordLoginInfo(String userId) {
        userService.updateLoginInfo(userId, IpUtils.getIpAddr(), DateUtils.getNowDate());
    }

    /**
     * 移除当前会话并异步记录退出日志。
     *
     * @return 本地化的退出成功提示
     */
    public String logout() {
        LoginUser user = SecurityUtils.getLoginUser();
        tokenService.delLoginUser(user.getToken());
        String message = MessageUtils.message("user.logout.success");
        AsyncManager.me().execute(AsyncFactory.recordLogininfor(user.getUsername(), Constants.LOGOUT, message));
        return message;
    }

    /**
     * 获取当前登录用户的资料和授权信息。
     *
     * @return 当前账号的登录信息
     */
    public SysLoginInfoVo currentInfo() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        Set<String> previous = loginUser.getPermissions();
        // 另一端修改昵称或头像后，重新加载也要看到数据库里的最新资料。
        if (!permissionService.refreshPermissions(loginUser)) {
            throw new ServiceException("当前用户不存在或已停用，请重新登录", HttpStatus.UNAUTHORIZED);
        }
        SysUser user = loginUser.getUser();
        Set<String> roles = permissionService.getRolePermission(user);
        Set<String> permissions = loginUser.getPermissions();
        if (!permissions.equals(previous)) {
            tokenService.refreshToken(loginUser);
        }
        Date updated = user.getPwdUpdateDate();
        boolean firstLogin = Convert.toInt(configService.selectConfigByKey(UserConstants.INIT_PASSWORD_MODIFY), 0)
                == UserConstants.INIT_PASSWORD_MODIFY_ENABLED;
        int validDays = Convert.toInt(configService.selectConfigByKey(UserConstants.PASSWORD_VALIDATE_DAYS), 0);
        return new SysLoginInfoVo()
                .setUser(SysUserConverter.sysUserToSysLoginInfoVoUserVo(user))
                .setRoles(roles)
                .setPermissions(permissions)
                .setPwdChrtype(Convert.toStr(configService.selectConfigByKey(UserConstants.ACCOUNT_CHRTYPE), "0"))
                .setIsDefaultModifyPwd(firstLogin && updated == null)
                .setIsPasswordExpired(validDays > 0 && (updated == null
                        || DateUtils.differentDaysByMillisecond(DateUtils.getNowDate(), updated) > validDays));
    }

    /**
     * 验证当前账号的密码以解除页面锁定。
     *
     * @param unlockScreenDto 包含解锁密码的请求
     */
    public void unlock(UnlockScreenDto unlockScreenDto) {
        SysUser user = userService.selectUserByUserName(SecurityUtils.getUsername());
        if (user == null) {
            throw new ServiceException("服务器超时，请重新登录");
        }
        if (!SecurityUtils.matchesPassword(unlockScreenDto.getPassword(), user.getPassword())) {
            throw new ServiceException("密码错误，请重新输入");
        }
    }

    /**
     * 按系统配置生成登录验证码并缓存正确答案。
     *
     * @return 验证码开关、图片和校验标识
     */
    public CaptchaVo captcha() {
        boolean enabled = configService.selectCaptchaEnabled();
        CaptchaVo result = new CaptchaVo().setCaptchaEnabled(enabled);
        if (!enabled) {
            return result;
        }
        String code;
        BufferedImage image;
        if (Constants.CAPTCHA_MATH.equals(RuoYiConfig.getCaptchaType())) {
            String challenge = captchaProducerMath.createText();
            int delimiter = challenge.lastIndexOf('@');
            code = challenge.substring(delimiter + 1);
            image = captchaProducerMath.createImage(challenge.substring(0, delimiter));
        } else {
            code = captchaProducer.createText();
            image = captchaProducer.createImage(code);
        }
        String uuid = IdUtil.simpleUUID();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "jpg", output);
            result.setUuid(uuid).setImg(Base64.encode(output.toByteArray()));
        } catch (IOException e) {
            ServiceException error = new ServiceException(e.getMessage());
            error.initCause(e);
            throw error;
        }
        redisCache.setCacheObject(CacheConstants.CAPTCHA_CODE_KEY + uuid, code, Constants.CAPTCHA_EXPIRATION, TimeUnit.MINUTES);
        return result;
    }
}
