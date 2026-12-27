package com.ruoyi.framework.web.service;

import cn.hutool.core.util.IdUtil;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.UserAgentUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.system.feign.AddressUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.crypto.SecretKey;

/**
 * token验证处理
 *
 * @author ruoyi
 */
@Component
@Log4j2
public class TokenService {
    /** 提交访问令牌的请求头名。 */
    @Value("${token.header}")
    private String header;

    /** 生成 JWT 签名密钥的配置值。 */
    @Value("${token.secret}")
    private String secret;

    /** 登录会话有效时长，单位为分钟。 */
    @Value("${token.expireTime}")
    private int expireTime;

    /** 每秒包含的毫秒数。 */
    protected static final long MILLIS_SECOND = 1000;

    /** 每分钟包含的毫秒数。 */
    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    /** 触发会话自动续期的二十分钟阈值，单位为毫秒。 */
    private static final Long MILLIS_MINUTE_TWENTY = 20 * 60 * 1000L;

    /** 保存登录会话和全局授权版本的缓存服务。 */
    @Autowired
    private RedisCache redisCache;

    /** 授权版本变化时刷新会话权限的服务。 */
    @Autowired
    private SysPermissionService permissionService;

    /**
     * 验证访问令牌并加载对应的登录会话，授权版本变化时刷新普通用户权限。
     *
     * @param request 携带访问令牌的请求
     * @return 当前用户会话，令牌或会话无效时为 null
     */
    public LoginUser getLoginUser(HttpServletRequest request) {
        // 获取请求携带的令牌
        String token = getToken(request);
        if (StringUtils.isNotEmpty(token)) {
            try {
                Claims claims = parseToken(token);
                // 解析对应的权限以及用户信息
                String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
                String userKey = getTokenKey(uuid);
                List<Object> entries = redisCache.getCacheObjects(List.of(userKey, CacheConstants.AUTHORIZATION_VERSION));
                if (!(entries.getFirst() instanceof LoginUser user)) {
                    return null;
                }
                if (user.getUser().isAdmin()) {
                    return user;
                }
                return currentSession(userKey, user, (String) entries.get(1));
            } catch (Exception e) {
                log.error("获取用户信息异常'{}'", e.getMessage());
            }
        }
        return null;
    }

    /**
     * 将带有会话标识的登录信息重新写入缓存并续期。
     *
     * @param loginUser 待保存的用户会话
     */
    public void setLoginUser(LoginUser loginUser) {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken())) {
            refreshToken(loginUser);
        }
    }

    /**
     * 删除指定标识对应的登录会话。
     *
     * @param token 登录会话标识
     */
    public void delLoginUser(String token) {
        if (StringUtils.isNotEmpty(token)) {
            String userKey = getTokenKey(token);
            redisCache.deleteObject(userKey);
        }
    }

    /**
     * 创建会话标识、缓存客户端信息并签发访问令牌。
     *
     * @param loginUser 本次登录生成的用户会话
     * @return 已签名的 JWT
     */
    public String createToken(LoginUser loginUser) {
        String token = IdUtil.randomUUID();
        loginUser.setToken(token);
        setUserAgent(loginUser);
        refreshToken(loginUser);

        Map<String, Object> claims = new HashMap<String, Object>();
        claims.put(Constants.LOGIN_USER_KEY, token);
        claims.put(Constants.JWT_USERNAME, loginUser.getUsername());
        return createToken(claims);
    }

    /**
     * 检查会话剩余时间，在距过期不超过二十分钟时续期。
     *
     * @param loginUser 待检查的用户会话
     */
    public void verifyToken(LoginUser loginUser) {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= MILLIS_MINUTE_TWENTY) {
            refreshToken(loginUser);
        }
    }

    /**
     * 以当前时间重算会话过期时间并更新缓存。
     *
     * @param loginUser 需要续期的登录会话
     */
    public void refreshToken(LoginUser loginUser) {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        // 根据uuid将loginUser缓存
        String userKey = getTokenKey(loginUser.getToken());
        redisCache.setCacheObject(userKey, loginUser, expireTime, TimeUnit.MINUTES);
    }

    /**
     * 根据请求头和来源地址补充会话的客户端信息。
     *
     * @param loginUser 待写入客户端信息的登录会话
     */
    public void setUserAgent(LoginUser loginUser) {
        String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        String ip = IpUtils.getIpAddr();
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        loginUser.setBrowser(UserAgentUtils.getBrowser(userAgent));
        loginUser.setOs(UserAgentUtils.getOperatingSystem(userAgent));
    }

    /**
     * 使用配置的密钥签名 JWT 声明。
     *
     * @param claims 待写入令牌的声明
     * @return 签名后的 JWT 字符串
     */
    private String createToken(Map<String, Object> claims) {
        return Jwts.builder()
                .claims(claims)
                .signWith(getSigningKey(), Jwts.SIG.HS512).compact();
    }

    /**
     * 根据配置的令牌密钥构建签名和验签用密钥。
     *
     * @return JWT 使用的对称密钥
     */
    private SecretKey getSigningKey() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-512");
            return Keys.hmacShaKeyFor(digest.digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-512 algorithm not available", e);
        }
    }

    /**
     * 校验 JWT 签名并解析令牌声明。
     *
     * @param token 客户端访问令牌
     * @return 验签后的 JWT 声明
     */
    private Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从验签后的 JWT 中读取主题字段。
     *
     * @param token 客户端访问令牌
     * @return 主题字段中的账号，未设置时为 null
     */
    public String getUsernameFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 从指定请求头读取令牌并移除认证方案前缀。
     *
     * @param request 当前 HTTP 请求
     * @return 去除前缀后的令牌，未提供请求头时为 null
     */
    private String getToken(HttpServletRequest request) {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX)) {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        return token;
    }

    /**
     * 按会话标识拼接登录缓存键。
     *
     * @param uuid 用户会话标识
     * @return Redis 中的登录会话键
     */
    private String getTokenKey(String uuid) {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }

    /**
     * 比对授权版本，权限变化时仅更新仍有效的会话并保留剩余有效期。
     *
     * @param key 登录会话缓存键
     * @param user 从缓存加载的会话
     * @param version 当前全局授权版本
     * @return 最新有效会话，账号或会话已失效时为 null
     */
    private LoginUser currentSession(String key, LoginUser user, String version) {
        if (version == null) {
            version = IdUtil.fastSimpleUUID();
            redisCache.setCacheObject(CacheConstants.AUTHORIZATION_VERSION, version);
        } else if (version.equals(user.getAuthorizationVersion())) {
            return user;
        }
        if (!permissionService.refreshPermissions(user)) {
            redisCache.deleteObject(key);
            return null;
        }
        user.setAuthorizationVersion(version);
        long remaining = user.getExpireTime() - System.currentTimeMillis();
        // 权限同步不改变登录时间或续期，也不能让已经强退的会话复活。
        return remaining > 0 && redisCache.updateCacheObjectIfPresent(key, user, remaining, TimeUnit.MILLISECONDS)
                ? user : null;
    }
}
