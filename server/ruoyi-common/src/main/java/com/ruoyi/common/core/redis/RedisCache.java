package com.ruoyi.common.core.redis;

import com.ruoyi.common.core.domain.vo.CacheInfoVo;
import com.ruoyi.common.core.domain.vo.CacheNameVo;
import com.ruoyi.common.core.domain.vo.CacheValueVo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import cn.hutool.core.util.StrUtil;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import com.ruoyi.common.constant.CacheConstants;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundSetOperations;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * spring redis 工具类
 *
 * @author ruoyi
 **/
@SuppressWarnings(value = {"unchecked", "rawtypes"})
@Component
public class RedisCache {
    /** 用于缓存对象和集合的 Redis 模板。 */
    @Autowired
    public RedisTemplate redisTemplate;

    /** 按字符串读取和写入键值的 Redis 模板。 */
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 按键写入缓存对象。
     *
     * @param <T> 缓存对象的类型
     * @param key 缓存键
     * @param value 待保存的值
     */
    public <T> void setCacheObject(final String key, final T value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /**
     * 写入缓存对象并指定有效期。
     *
     * @param <T> 缓存对象的类型
     * @param key 缓存键
     * @param value 待保存的值
     * @param timeout 有效时长
     * @param timeUnit 有效时长的单位
     */
    public <T> void setCacheObject(final String key, final T value, final Integer timeout, final TimeUnit timeUnit) {
        redisTemplate.opsForValue().set(key, value, timeout, timeUnit);
    }

    /**
     * 仅更新仍有效的缓存，防止并发注销、强退或过期后重新写入。
     *
     * @param <T> 缓存对象的类型
     * @param key 缓存键
     * @param value 替换原值的新对象
     * @param timeout 新的有效时长
     * @param unit 有效时长的单位
     * @return 键仍存在且更新成功时为 true
     */
    public <T> boolean updateCacheObjectIfPresent(String key, T value, long timeout, TimeUnit unit) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfPresent(key, value, timeout, unit));
    }

    /**
     * 以秒为单位更新缓存有效期。
     *
     * @param key 缓存键
     * @param timeout 有效秒数
     * @return 设置成功时为 true
     */
    public boolean expire(final String key, final long timeout) {
        return expire(key, timeout, TimeUnit.SECONDS);
    }

    /**
     * 按给定时间单位更新缓存有效期。
     *
     * @param key 缓存键
     * @param timeout 有效时长
     * @param unit 有效时长的单位
     * @return 设置成功时为 true
     */
    public boolean expire(final String key, final long timeout, final TimeUnit unit) {
        return redisTemplate.expire(key, timeout, unit);
    }

    /**
     * 读取缓存键剩余的有效秒数。
     *
     * @param key 缓存键
     * @return 剩余秒数，-1 表示永久有效，-2 表示键不存在
     */
    public long getExpire(final String key) {
        return redisTemplate.getExpire(key);
    }

    /**
     * 检查缓存键是否存在。
     *
     * @param key 缓存键
     * @return 键存在时为 true
     */
    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    /**
     * 读取指定键对应的对象。
     *
     * @param <T> 缓存对象的类型
     * @param key 缓存键
     * @return 缓存值，未命中时为 null
     */
    public <T> T getCacheObject(final String key) {
        ValueOperations<String, T> operation = redisTemplate.opsForValue();
        return operation.get(key);
    }

    /**
     * 删除一个缓存键。
     *
     * @param key 缓存键
     * @return 实际删除时为 true
     */
    public boolean deleteObject(final String key) {
        return redisTemplate.delete(key);
    }

    /**
     * 一次删除指定的多个缓存键。
     *
     * @param collection 待删除的键集合
     * @return 至少删除一个键时为 true
     */
    public boolean deleteObject(final Collection collection) {
        return redisTemplate.delete(collection) > 0;
    }

    /**
     * 按输入顺序将元素追加到 Redis 列表尾部。
     *
     * @param <T> 集合元素的类型
     * @param key 列表键
     * @param dataList 待追加的元素
     * @return 追加后的列表长度，未取得长度时为 0
     */
    public <T> long setCacheList(final String key, final List<T> dataList) {
        Long count = redisTemplate.opsForList().rightPushAll(key, dataList);
        return count == null ? 0 : count;
    }

    /**
     * 按列表原有顺序读取所有元素。
     *
     * @param <T> 集合元素的类型
     * @param key 列表键
     * @return 从头到尾的元素列表
     */
    public <T> List<T> getCacheList(final String key) {
        return redisTemplate.opsForList().range(key, 0, -1);
    }

    /**
     * 逐个向 Redis 集合添加成员。
     *
     * @param <T> 集合元素的类型
     * @param key 集合键
     * @param dataSet 待加入的成员
     * @return 绑定到该键的集合操作对象
     */
    public <T> BoundSetOperations<String, T> setCacheSet(final String key, final Set<T> dataSet) {
        BoundSetOperations<String, T> setOperation = redisTemplate.boundSetOps(key);
        Iterator<T> it = dataSet.iterator();
        while (it.hasNext()) {
            setOperation.add(it.next());
        }
        return setOperation;
    }

    /**
     * 读取 Redis 集合中的全部成员。
     *
     * @param <T> 集合元素的类型
     * @param key 集合键
     * @return 去重后的成员集合
     */
    public <T> Set<T> getCacheSet(final String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * 将字段批量写入 Redis 哈希，保留未传入的字段。
     *
     * @param <T> 哈希表中各字段的值类型
     * @param key 哈希键
     * @param dataMap 字段名与值的映射，传入 null 时跳过
     */
    public <T> void setCacheMap(final String key, final Map<String, T> dataMap) {
        if (dataMap != null) {
            redisTemplate.opsForHash().putAll(key, dataMap);
        }
    }

    /**
     * 读取 Redis 哈希的全部字段。
     *
     * @param <T> 哈希表中各字段的值类型
     * @param key 哈希键
     * @return 字段名与缓存值的映射
     */
    public <T> Map<String, T> getCacheMap(final String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * 写入 Redis 哈希中的单个字段。
     *
     * @param <T> 哈希表中各字段的值类型
     * @param key 哈希键
     * @param hKey 字段名
     * @param value 字段值
     */
    public <T> void setCacheMapValue(final String key, final String hKey, final T value) {
        redisTemplate.opsForHash().put(key, hKey, value);
    }

    /**
     * 读取 Redis 哈希中的单个字段。
     *
     * @param <T> 哈希表中各字段的值类型
     * @param key 哈希键
     * @param hKey 字段名
     * @return 字段值，未命中时为 null
     */
    public <T> T getCacheMapValue(final String key, final String hKey) {
        HashOperations<String, String, T> opsForHash = redisTemplate.opsForHash();
        return opsForHash.get(key, hKey);
    }

    /**
     * 批量读取同一个 Redis 哈希中的字段。
     *
     * @param <T> 哈希表中各字段的值类型
     * @param key 哈希键
     * @param hKeys 待读取的字段名
     * @return 与字段顺序对应的值列表
     */
    public <T> List<T> getMultiCacheMapValue(final String key, final Collection<Object> hKeys) {
        return redisTemplate.opsForHash().multiGet(key, hKeys);
    }

    /**
     * 删除 Redis 哈希中的指定字段。
     *
     * @param key 哈希键
     * @param hKey 待删除的字段名
     * @return 成功删除字段时为 true
     */
    public boolean deleteCacheMapValue(final String key, final String hKey) {
        return redisTemplate.opsForHash().delete(key, hKey) > 0;
    }

    /**
     * 按 Redis 键模式查找缓存键。
     *
     * @param pattern 匹配模式，可包含通配符
     * @return 符合模式的完整键名集合
     */
    public Collection<String> keys(final String pattern) {
        return redisTemplate.keys(pattern);
    }

    /**
     * 按输入顺序批量读取缓存对象。
     *
     * @param <T> 集合元素的类型
     * @param keys 待读取的键集合
     * @return 与键一一对应的缓存值，空集合返回空列表
     */
    public <T> List<T> getCacheObjects(Collection<String> keys) {
        if (keys.isEmpty()) {
            return List.of();
        }
        ValueOperations<String, T> operation = redisTemplate.opsForValue();
        return operation.multiGet(keys);
    }

    /**
     * 读取 Redis 实例状态、当前库键数和命令调用次数。
     *
     * @return 供缓存监控展示的运行快照
     */
    public CacheInfoVo cacheInfo() {
        Properties info = stringRedisTemplate.execute((RedisCallback<Properties>) (RedisConnection connection) ->
                connection.serverCommands().info());
        Properties commands = stringRedisTemplate.execute((RedisCallback<Properties>) (RedisConnection connection) ->
                connection.serverCommands().info("commandstats"));
        Long dbSize = stringRedisTemplate.execute((RedisCallback<Long>) (RedisConnection connection) ->
                connection.serverCommands().dbSize());

        CacheInfoVo.Info redisInfo = new CacheInfoVo.Info()
                .setRedisVersion(info.getProperty("redis_version"))
                .setRedisMode(info.getProperty("redis_mode"))
                .setTcpPort(info.getProperty("tcp_port"))
                .setConnectedClients(info.getProperty("connected_clients"))
                .setUptimeInDays(info.getProperty("uptime_in_days"))
                .setUsedMemoryHuman(info.getProperty("used_memory_human"))
                .setUsedCpuUserChildren(info.getProperty("used_cpu_user_children"))
                .setMaxmemoryHuman(info.getProperty("maxmemory_human"))
                .setAofEnabled(info.getProperty("aof_enabled"))
                .setRdbLastBgsaveStatus(info.getProperty("rdb_last_bgsave_status"))
                .setInstantaneousInputKbps(info.getProperty("instantaneous_input_kbps"))
                .setInstantaneousOutputKbps(info.getProperty("instantaneous_output_kbps"));
        List<CacheInfoVo.CommandStat> commandStats = new ArrayList<CacheInfoVo.CommandStat>();
        for (String key : commands.stringPropertyNames()) {
            commandStats.add(new CacheInfoVo.CommandStat()
                    .setName(StrUtil.removePrefix(key, "cmdstat_"))
                    .setValue(StrUtil.subBetween(commands.getProperty(key), "calls=", ",usec")));
        }
        return new CacheInfoVo().setDbSize(dbSize).setInfo(redisInfo).setCommandStats(commandStats);
    }

    /**
     * 列出缓存管理页面可用的业务分组。
     *
     * @return 各分组的键前缀和说明
     */
    public List<CacheNameVo> cacheNames() {
        return List.of(
                new CacheNameVo(CacheConstants.LOGIN_TOKEN_KEY, "用户信息"),
                new CacheNameVo(CacheConstants.SYS_CONFIG_KEY, "配置信息"),
                new CacheNameVo(CacheConstants.SYS_DICT_KEY, "数据字典"),
                new CacheNameVo(CacheConstants.CAPTCHA_CODE_KEY, "验证码"),
                new CacheNameVo(CacheConstants.REPEAT_SUBMIT_KEY, "防重提交"),
                new CacheNameVo(CacheConstants.RATE_LIMIT_KEY, "限流处理"),
                new CacheNameVo(CacheConstants.PWD_ERR_CNT_KEY, "密码错误次数"));
    }

    /**
     * 按业务分组前缀查找并排序。
     *
     * @param cacheName 缓存键前缀
     * @return 按键名字典序排列的完整键名
     * @throws ServiceException 分组不在缓存管理列表中
     */
    public Set<String> cacheKeys(String cacheName) {
        checkCacheName(cacheName);
        return new TreeSet<String>(keys(cacheName + "*"));
    }

    /**
     * 读取字符串值并从展示用键名中去掉分组前缀。
     *
     * @param cacheName 缓存键前缀
     * @param cacheKey 包含前缀的完整键名
     * @return 分组、组内键名及缓存原文
     * @throws ServiceException 分组不可管理或键不属于该分组
     */
    public CacheValueVo cacheValue(String cacheName, String cacheKey) {
        checkCacheName(cacheName);
        if (!StrUtil.startWith(cacheKey, cacheName)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        return new CacheValueVo().setCacheName(StrUtil.removeSuffix(cacheName, ":"))
                .setCacheKey(StrUtil.removePrefix(cacheKey, cacheName))
                .setCacheValue(stringRedisTemplate.opsForValue().get(cacheKey));
    }

    /**
     * 只允许选择管理页面已列出的完整分组，避免客户端传入通配符。
     *
     * @param cacheName 缓存分组前缀
     * @throws ServiceException 分组不在缓存管理列表中
     */
    private void checkCacheName(String cacheName) {
        if (cacheNames().stream().noneMatch((CacheNameVo group) -> group.getCacheName().equals(cacheName))) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
    }

    /**
     * 清理缓存管理列表中指定的单个键。
     *
     * @param cacheKey 带有分组前缀的完整缓存键
     * @throws ServiceException 键不属于任何可管理分组
     */
    public void clearCacheKey(String cacheKey) {
        if (cacheNames().stream().noneMatch((CacheNameVo group) -> StrUtil.startWith(cacheKey, group.getCacheName()))) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        deleteObject(cacheKey);
    }

    /**
     * 删除所有匹配指定前缀的缓存键。
     *
     * @param cacheName 缓存键前缀，空字符串会匹配当前库全部键
     * @throws ServiceException 非空分组不在缓存管理列表中
     */
    public void clearCacheName(String cacheName) {
        if (!"".equals(cacheName)) {
            checkCacheName(cacheName);
        }
        Collection<String> cacheKeys = keys(cacheName + "*");
        if (!cacheKeys.isEmpty()) {
            deleteObject(cacheKeys);
        }
    }
}
