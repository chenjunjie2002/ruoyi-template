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
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/monitor/cache")
public class CacheController {
    @Autowired
    private RedisCache redisCache;

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping
    public R<CacheInfoVo> getInfo(@RequestBody CacheDetailDto request) {
        return R.ok(redisCache.cacheInfo());
    }

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/getNames")
    public R<List<CacheNameVo>> cache(@RequestBody CacheNamesDto request) {
        return R.ok(redisCache.cacheNames());
    }

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/getKeys")
    public R<Set<String>> getCacheKeys(@Valid @RequestBody CacheKeysDto request) {
        return R.ok(redisCache.cacheKeys(request.getCacheName()));
    }

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/getValue")
    public R<CacheValueVo> getCacheValue(@Valid @RequestBody CacheValueDto request) {
        return R.ok(redisCache.cacheValue(request.getCacheName(), request.getCacheKey()));
    }

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/clearCacheName")
    public R<Void> clearCacheName(@Valid @RequestBody CacheClearNameDto request) {
        redisCache.clearCacheName(request.getCacheName());
        return R.ok();
    }

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/clearCacheKey")
    public R<Void> clearCacheKey(@Valid @RequestBody CacheClearKeyDto request) {
        redisCache.deleteObject(request.getCacheKey());
        return R.ok();
    }

    @PreAuthorize("@ss.hasPermi('monitor:cache:list')")
    @PostMapping("/clearCacheAll")
    public R<Void> clearCacheAll(@RequestBody CacheClearAllDto request) {
        redisCache.clearCacheName("");
        return R.ok();
    }
}
