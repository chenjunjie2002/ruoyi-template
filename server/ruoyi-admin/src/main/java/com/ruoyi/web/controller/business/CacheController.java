package com.ruoyi.web.controller.business;

import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.CacheClearAllDto;
import com.ruoyi.common.core.domain.dto.CacheClearKeyDto;
import com.ruoyi.common.core.domain.dto.CacheClearNameDto;
import com.ruoyi.common.core.domain.dto.CacheDetailDto;
import com.ruoyi.common.core.domain.dto.CacheKeysDto;
import com.ruoyi.common.core.domain.dto.CacheNamesDto;
import com.ruoyi.common.core.domain.dto.CacheValueDto;
import com.ruoyi.common.core.domain.vo.CacheInfoVo;
import com.ruoyi.common.core.domain.vo.CacheNameVo;
import com.ruoyi.common.core.domain.vo.CacheValueVo;
import com.ruoyi.common.core.redis.RedisCache;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * 缓存监控
 * 查询 Redis 运行状态，按分组、单键或整个库清理缓存。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/cache")
public class CacheController {
    @Autowired
    private RedisCache redisCache;

    /**
     * 获取 Redis 运行概况
     * 读取当前 Redis 数据库的键数、实例信息和命令统计。需要 monitor:cache:list 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 键总数、运行指标和命令调用次数
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping
    public R<CacheInfoVo> getInfo(@RequestBody CacheDetailDto request) {
        return R.ok(redisCache.cacheInfo());
    }

    /**
     * 获取缓存分组
     * 列出系统预设的缓存键前缀及其用途。需要 monitor:cache:list 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 缓存分组列表
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/getNames")
    public R<List<CacheNameVo>> cache(@RequestBody CacheNamesDto request) {
        return R.ok(redisCache.cacheNames());
    }

    /**
     * 查询分组下的缓存键
     * 按缓存分组前缀匹配，并按键名排序。需要 monitor:cache:list 权限。
     *
     * @param request 从分组列表取得的缓存键前缀
     * @return 含分组前缀的完整键名集合
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/getKeys")
    public R<Set<String>> getCacheKeys(@Valid @RequestBody CacheKeysDto request) {
        return R.ok(redisCache.cacheKeys(request.getCacheName()));
    }

    /**
     * 查询单个缓存值
     * 使用完整键名读取字符串值，响应中的展示键名已去掉分组前缀。需要 monitor:cache:list 权限。
     *
     * @param request 分组前缀及完整键名
     * @return 分组名、展示键名和缓存内容
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/getValue")
    public R<CacheValueVo> getCacheValue(@Valid @RequestBody CacheValueDto request) {
        return R.ok(redisCache.cacheValue(request.getCacheName(), request.getCacheKey()));
    }

    /**
     * 清空缓存分组
     * 删除当前 Redis 数据库中匹配该前缀的全部缓存。需要 monitor:cache:list 权限。
     *
     * @param request 待清理的缓存键前缀
     * @return 分组清理结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/clearCacheName")
    public R<Void> clearCacheName(@Valid @RequestBody CacheClearNameDto request) {
        redisCache.clearCacheName(request.getCacheName());
        return R.ok();
    }

    /**
     * 删除单个缓存键
     * 使用 getKeys 返回的完整键名删除一条缓存。需要 monitor:cache:list 权限。
     *
     * @param request 含分组前缀的完整键名
     * @return 缓存删除结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/clearCacheKey")
    public R<Void> clearCacheKey(@Valid @RequestBody CacheClearKeyDto request) {
        redisCache.clearCacheKey(request.getCacheKey());
        return R.ok();
    }

    /**
     * 清空当前 Redis 数据库的缓存
     * 删除当前库中的全部键，包括登录会话和验证码，可能导致用户退出登录。需要 monitor:cache:list 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 全部缓存清理结果
     */
    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/clearCacheAll")
    public R<Void> clearCacheAll(@RequestBody CacheClearAllDto request) {
        redisCache.clearCacheName("");
        return R.ok();
    }
}
