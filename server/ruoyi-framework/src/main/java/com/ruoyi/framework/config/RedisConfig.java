package com.ruoyi.framework.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.constant.HolidayConstants;
import com.ruoyi.common.core.domain.vo.HolidayCalendarVo;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurerSupport;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * redis配置
 *
 * @author ruoyi
 */
@SuppressWarnings("deprecation")
@Configuration
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 2)
public class RedisConfig extends CachingConfigurerSupport {
    /**
     * 配置字符串键以及使用 Fastjson2 保存的普通值和哈希值。
     *
     * @param connectionFactory Redis 连接工厂
     * @return 应用读写缓存使用的模板
     */
    @Bean
    @SuppressWarnings(value = {"unchecked", "rawtypes"})
    public RedisTemplate<Object, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<Object, Object> template = new RedisTemplate<Object, Object>();
        template.setConnectionFactory(connectionFactory);

        FastJson2JsonRedisSerializer serializer = new FastJson2JsonRedisSerializer(Object.class);

        // 使用StringRedisSerializer来序列化和反序列化redis的key值
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(serializer);

        // Hash的key也采用StringRedisSerializer的序列化方式
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(serializer);

        template.afterPropertiesSet();
        return template;
    }

    /**
     * 将缓存读写异常记为告警，保留查询回源和已提交的同步结果。
     *
     * @return 记录缓存异常的处理器
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }

    /**
     * 配置节假日缓存序列化、有效期和事务提交后的缓存更新。
     *
     * @param mapper 支持年度日历类型的 JSON 映射器
     * @return 年度日历缓存定制器
     */
    @Bean
    public RedisCacheManagerBuilderCustomizer holidayCache(ObjectMapper mapper) {
        Jackson2JsonRedisSerializer<HolidayCalendarVo> serializer =
                new Jackson2JsonRedisSerializer<HolidayCalendarVo>(mapper, HolidayCalendarVo.class);
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig().disableCachingNullValues()
                .entryTtl(HolidayConstants.CACHE_TTL)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
        return (RedisCacheManager.RedisCacheManagerBuilder builder) -> builder.transactionAware()
                .withCacheConfiguration(HolidayConstants.CACHE, config);
    }

    /**
     * 将限流 Lua 文本包装成返回计数的 Redis 脚本。
     *
     * @return 可执行的限流脚本
     */
    @Bean
    public DefaultRedisScript<Long> limitScript() {
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<Long>();
        redisScript.setScriptText(limitScriptText());
        redisScript.setResultType(Long.class);
        return redisScript;
    }

    /**
     * 生成在同一窗口内递增计数并仅在首次访问时设置过期时间的脚本。
     *
     * @return Redis 执行的 Lua 脚本正文
     */
    private String limitScriptText() {
        return "local key = KEYS[1]\n" +
                "local count = tonumber(ARGV[1])\n" +
                "local time = tonumber(ARGV[2])\n" +
                "local current = redis.call('get', key);\n" +
                "if current and tonumber(current) > count then\n" +
                "    return tonumber(current);\n" +
                "end\n" +
                "current = redis.call('incr', key)\n" +
                "if tonumber(current) == 1 then\n" +
                "    redis.call('expire', key, time)\n" +
                "end\n" +
                "return tonumber(current);";
    }
}
