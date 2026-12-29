package com.ruoyi.system.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.DeleteFlag;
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

/**
 * 管理系统参数及其缓存。
 *
 * @author ruoyi
 */
@Service
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements ISysConfigService {
    @Autowired
    private RedisCache redisCache;

    /** 服务初始化时将系统参数加载到缓存。 */
    @PostConstruct
    public void init() {
        loadingConfigCache();
    }

    /**
     * 按主键读取系统参数。
     *
     * @param configId 系统参数编号
     * @return 参数记录，不存在时返回 null
     */
    @Override
    public SysConfig selectConfigById(String configId) {
        return getById(configId);
    }

    /**
     * 按键名读取系统参数值，缓存未命中时查询数据库并回填。
     *
     * @param configKey 参数键名
     * @return 记录不存在时返回空字符串，记录存在时原样返回参数值，允许为 null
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
     * 读取登录验证码开关，未配置或值为空时默认开启。
     *
     * @return 是否启用登录验证码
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
     * 按条件查询全部系统参数，用于导出等不分页的场景。
     *
     * @param config 系统参数筛选条件
     * @return 匹配的系统参数列表
     */
    @Override
    public List<SysConfig> selectConfigList(SysConfigQueryPojo config) {
        return baseMapper.selectConfigList(config, null);
    }

    /**
     * 分页查询系统参数。
     *
     * @param config 系统参数筛选条件
     * @param page 请求页码和每页条数
     * @return 填入系统参数列表和总数的分页对象
     */
    @Override
    public IPage<SysConfig> selectConfigList(SysConfigQueryPojo config, IPage<SysConfig> page) {
        return page.setRecords(baseMapper.selectConfigList(config, page));
    }

    /**
     * 校验键名唯一性并新增系统参数，事务提交后写入缓存。
     *
     * @param config 包含键名和参数值的新增记录
     * @return 新增成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.CONFIG, objectType = ChangeObjectType.CONFIG, action = ChangeAction.CREATE,
            idField = SysConfig.Fields.id)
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
     * 校验键名及版本后更新参数，提交后清除失效的旧键并刷新缓存。
     *
     * @param config 携带原版本号的参数变更信息
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.CONFIG, objectType = ChangeObjectType.CONFIG, action = ChangeAction.UPDATE,
            idField = SysConfig.Fields.id)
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

    /**
     * 根据参数键名直接查询数据库。
     *
     * @param key 参数键名
     * @return 匹配的参数记录，不存在时返回 null
     */
    private SysConfig findByKey(String key) {
        return lambdaQuery().eq(SysConfig::getConfigKey, key).one();
    }

    /**
     * 批量锁定并逻辑删除非内置参数，事务提交后清除对应缓存。
     *
     * @param configIds 待删除的系统参数编号数组
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.CONFIG, objectType = ChangeObjectType.CONFIG, action = ChangeAction.DELETE)
    public void deleteConfigByIds(String[] configIds) {
        if (configIds == null || configIds.length == 0 || Arrays.stream(configIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        List<String> ids = Arrays.stream(configIds).distinct().sorted().toList();
        List<SysConfig> configs = baseMapper.lockForRemoval(ids);
        SysConfigServiceImplFacility.checkRemovable(configs);
        int rows = baseMapper.update(new SysConfig(), Wrappers.<SysConfig>lambdaUpdate()
                .in(SysConfig::getId, ids)
                .set(SysConfig::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysConfig::getVersion, 1));
        if (rows != ids.size()) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        List<String> keys = configs.stream().map((SysConfig row) -> SysConfigServiceImplFacility.getCacheKey(row.getConfigKey())).toList();
        SpringUtils.afterCommit(() -> redisCache.deleteObject(keys));
    }

    /** 按键名将全部系统参数写入缓存。 */
    @Override
    public void loadingConfigCache() {
        List<SysConfig> configsList = baseMapper.selectConfigList(new SysConfigQueryPojo(), null);
        for (SysConfig config : configsList) {
            redisCache.setCacheObject(SysConfigServiceImplFacility.getCacheKey(config.getConfigKey()), config.getConfigValue());
        }
    }

    /** 清除系统参数前缀下的全部缓存项。 */
    @Override
    public void clearConfigCache() {
        Collection<String> keys = redisCache.keys(CacheConstants.SYS_CONFIG_KEY + "*");
        redisCache.deleteObject(keys);
    }

    /** 先清除系统参数缓存，再从数据库重新加载。 */
    @Override
    public void resetConfigCache() {
        clearConfigCache();
        loadingConfigCache();
    }

    /**
     * 批量插入系统参数，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的系统参数列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysConfig> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除系统参数，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的系统参数主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新系统参数，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysConfig> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增系统参数，空值字段使用数据库列的默认值。
     *
     * @param list 非空的系统参数列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysConfig> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入系统参数，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的系统参数
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysConfig record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入系统参数，遇到重复键时更新相应字段。
     *
     * @param record 待写入的系统参数，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysConfig record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}
