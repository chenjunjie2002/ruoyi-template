package com.ruoyi.framework.web.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.security.context.AuthenticationContextHolder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 登录密码方法
 *
 * @author ruoyi
 */
@Component
public class SysPasswordService {
    /** 按账号记录连续密码失败次数的缓存服务。 */
    @Autowired
    private RedisCache redisCache;

    /** 允许的最大连续密码错误次数。 */
    @Value(value = "${user.password.maxRetryCount}")
    private int maxRetryCount;

    /** 密码连续出错后的锁定时长，单位为分钟。 */
    @Value(value = "${user.password.lockTime}")
    private int lockTime;

    /**
     * 按账号构造密码错误次数的 Redis 键。
     *
     * @param username 登录账号
     * @return 记录该账号连续失败次数的缓存键
     */
    private String getCacheKey(String username) {
        return CacheConstants.PWD_ERR_CNT_KEY + username;
    }

    /**
     * 校验当前认证请求的密码，按账号累计失败次数并在成功时清除记录。
     *
     * @param user 待验证的用户及其密码摘要
     */
    public void validate(SysUser user) {
        Authentication usernamePasswordAuthenticationToken = AuthenticationContextHolder.getContext();
        String username = usernamePasswordAuthenticationToken.getName();
        String password = usernamePasswordAuthenticationToken.getCredentials().toString();

        Integer retryCount = redisCache.getCacheObject(getCacheKey(username));

        if (retryCount == null) {
            retryCount = 0;
        }

        if (retryCount >= maxRetryCount) {
            throw new ServiceException(MessageUtils.message("user.password.retry.limit.exceed", maxRetryCount, lockTime));
        }

        if (!matches(user, password)) {
            retryCount = retryCount + 1;
            redisCache.setCacheObject(getCacheKey(username), retryCount, lockTime, TimeUnit.MINUTES);
            throw new ServiceException(MessageUtils.message("user.password.not.match"));
        }
        clearLoginRecordCache(username);
    }

    /**
     * 比较输入密码与用户已保存的密码摘要。
     *
     * @param user 持有密码摘要的用户
     * @param rawPassword 待验证的明文密码
     * @return 密码匹配时为 true
     */
    public boolean matches(SysUser user, String rawPassword) {
        return SecurityUtils.matchesPassword(rawPassword, user.getPassword());
    }

    /**
     * 清除指定账号的密码重试记录。
     *
     * @param loginName 登录账号
     */
    public void clearLoginRecordCache(String loginName) {
        if (redisCache.hasKey(getCacheKey(loginName))) {
            redisCache.deleteObject(getCacheKey(loginName));
        }
    }
}
