package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysConfigMapper;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.impl.facility.SysConfigServiceImplFacility;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 参数配置 服务层实现
 *
 * @author ruoyi
 */
@Service
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements ISysConfigService {
    @Autowired
    private RedisCache redisCache;

    /**
     * 项目启动时，初始化参数到缓存
     */
    @PostConstruct
    public void init() {
        loadingConfigCache();
    }

    /**
     * 查询参数配置信息
     *
     * @param configId 参数配置ID
     * @return 参数配置信息
     */
    @Override
    public SysConfig selectConfigById(String configId) {
        return getById(configId);
    }

    /**
     * 根据键名查询参数配置信息
     *
     * @param configKey 参数key
     * @return 参数键值
     */
    @Override
    public String selectConfigByKey(String configKey) {
        String configValue = Convert.toStr(redisCache.getCacheObject(SysConfigServiceImplFacility.getCacheKey(configKey)));
        if (StringUtils.isNotEmpty(configValue)) {
            return configValue;
        }
        SysConfig retConfig = findByKey(configKey);
        if (StringUtils.isNotNull(retConfig)) {
            redisCache.setCacheObject(SysConfigServiceImplFacility.getCacheKey(configKey), retConfig.getConfigValue());
            return retConfig.getConfigValue();
        }
        return StringUtils.EMPTY;
    }

    /**
     * 获取验证码开关
     *
     * @return true开启，false关闭
     */
    @Override
    public boolean selectCaptchaEnabled() {
        String captchaEnabled = selectConfigByKey("sys.account.captchaEnabled");
        if (StringUtils.isEmpty(captchaEnabled)) {
            return true;
        }
        return Convert.toBool(captchaEnabled);
    }

    /**
     * 查询参数配置列表
     *
     * @param config 参数配置信息
     * @return 参数配置集合
     */
    @Override
    public List<SysConfig> selectConfigList(SysConfigQueryPojo config) {
        return baseMapper.selectConfigList(config, null);
    }

    @Override
    public IPage<SysConfig> selectConfigList(SysConfigQueryPojo config, IPage<SysConfig> page) {
        return page.setRecords(baseMapper.selectConfigList(config, page));
    }

    /**
     * 新增参数配置
     *
     * @param config 参数配置信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = CONFIG, action = CREATE, idField = SysConfig.Fields.id)
    public int insertConfig(SysConfig config) {
        SysConfigServiceImplFacility.checkUnique(config, findByKey(config.getConfigKey()), true);
        int rows = baseMapper.insert(config);
        if (rows != 1) {
            throw new ServiceException(ErrorCodeEnums.FAIL);
        }
        SpringUtils.afterCommit(() -> redisCache.setCacheObject(
                SysConfigServiceImplFacility.getCacheKey(config.getConfigKey()), config.getConfigValue()));
        return rows;
    }

    /**
     * 修改参数配置
     *
     * @param config 参数配置信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = CONFIG, action = UPDATE, idField = SysConfig.Fields.id)
    public int updateConfig(SysConfig config) {
        SysConfigServiceImplFacility.checkUnique(config, findByKey(config.getConfigKey()), false);
        SysConfig current = getById(config.getId());
        if (current == null) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        if (config.getVersion() == null || baseMapper.updateById(config) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        SpringUtils.afterCommit(() -> {
            if (!StringUtils.equals(current.getConfigKey(), config.getConfigKey())) {
                redisCache.deleteObject(SysConfigServiceImplFacility.getCacheKey(current.getConfigKey()));
            }
            redisCache.setCacheObject(SysConfigServiceImplFacility.getCacheKey(config.getConfigKey()), config.getConfigValue());
        });
        return 1;
    }

    private SysConfig findByKey(String key) {
        return lambdaQuery().eq(SysConfig::getConfigKey, key).one();
    }

    /**
     * 批量删除参数信息
     *
     * @param configIds 需要删除的参数ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = CONFIG, action = DELETE)
    public void deleteConfigByIds(String[] configIds) {
        if (configIds == null || configIds.length == 0 || Arrays.stream(configIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(configIds).distinct().sorted().toList();
        List<SysConfig> configs = baseMapper.lockForRemoval(ids);
        SysConfigServiceImplFacility.checkRemovable(configs);
        int rows = baseMapper.update(new SysConfig(), Wrappers.<SysConfig>lambdaUpdate()
                .in(SysConfig::getId, ids)
                .set(SysConfig::getDelFlag, Constants.DELETED)
                .setIncrBy(SysConfig::getVersion, 1));
        if (rows != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        List<String> keys = configs.stream().map((SysConfig row) -> SysConfigServiceImplFacility.getCacheKey(row.getConfigKey())).toList();
        SpringUtils.afterCommit(() -> redisCache.deleteObject(keys));
    }

    /**
     * 加载参数缓存数据
     */
    @Override
    public void loadingConfigCache() {
        List<SysConfig> configsList = baseMapper.selectConfigList(new SysConfigQueryPojo(), null);
        for (SysConfig config : configsList) {
            redisCache.setCacheObject(SysConfigServiceImplFacility.getCacheKey(config.getConfigKey()), config.getConfigValue());
        }
    }

    /**
     * 清空参数缓存数据
     */
    @Override
    public void clearConfigCache() {
        Collection<String> keys = redisCache.keys(CacheConstants.SYS_CONFIG_KEY + "*");
        redisCache.deleteObject(keys);
    }

    /**
     * 重置参数缓存数据
     */
    @Override
    public void resetConfigCache() {
        clearConfigCache();
        loadingConfigCache();
    }

    @Override
    public int batchInsertOrUpdate(List<SysConfig> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysConfig> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysConfig> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysConfig record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysConfig record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
