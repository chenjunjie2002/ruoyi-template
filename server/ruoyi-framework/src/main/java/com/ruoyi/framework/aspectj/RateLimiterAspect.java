package com.ruoyi.framework.aspectj;

import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import lombok.extern.log4j.Log4j2;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

/**
 * 限流处理
 *
 * @author ruoyi
 */
@Aspect
@Component
@Log4j2
public class RateLimiterAspect {
    /** 执行限流脚本的 Redis 模板。 */
    private RedisTemplate<Object, Object> redisTemplate;

    /** 统计时间窗口内请求次数的 Lua 脚本。 */
    private RedisScript<Long> limitScript;

    /**
     * 注入执行限流脚本的 Redis 模板。
     *
     * @param redisTemplate 限流计数用的 Redis 模板
     */
    @Autowired
    public void setRedisTemplate1(RedisTemplate<Object, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 注入用于原子计数的限流脚本。
     *
     * @param limitScript 返回窗口内请求次数的脚本
     */
    @Autowired
    public void setLimitScript(RedisScript<Long> limitScript) {
        this.limitScript = limitScript;
    }

    /**
     * 在目标方法执行前增加窗口计数，超过限额或计数失败时拒绝调用。
     *
     * @param point 当前受限方法的连接点
     * @param rateLimiter 窗口长度、计数上限和限流维度
     * @throws Throwable 请求超过限额或限流脚本执行失败时
     */
    @Before("@annotation(rateLimiter)")
    public void doBefore(JoinPoint point, RateLimiter rateLimiter) throws Throwable {
        int time = rateLimiter.time();
        int count = rateLimiter.count();

        String combineKey = getCombineKey(rateLimiter, point);
        List<Object> keys = Collections.singletonList(combineKey);
        try {
            Long number = redisTemplate.execute(limitScript, keys, count, time);
            if (StringUtils.isNull(number) || number.intValue() > count) {
                throw new ServiceException("访问过于频繁，请稍候再试");
            }
            log.info("限制请求'{}',当前请求'{}',缓存key'{}'", count, number.intValue(), combineKey);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            ServiceException failure = new ServiceException("服务器限流异常，请稍候再试");
            failure.initCause(e);
            throw failure;
        }
    }

    /**
     * 按规则组合键前缀、可选的来源 IP 和方法标识。
     *
     * @param rateLimiter 限流规则
     * @param point 提供类名和方法名的连接点
     * @return 本次计数使用的 Redis 键
     */
    public String getCombineKey(RateLimiter rateLimiter, JoinPoint point) {
        StringBuffer stringBuffer = new StringBuffer(rateLimiter.key());
        if (rateLimiter.limitType() == LimitType.IP) {
            stringBuffer.append(IpUtils.getIpAddr()).append("-");
        }
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        Class<?> targetClass = method.getDeclaringClass();
        stringBuffer.append(targetClass.getName()).append("-").append(method.getName());
        return stringBuffer.toString();
    }
}
