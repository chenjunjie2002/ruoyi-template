package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

/** 校验系统参数的键名和删除限制，构造缓存键。 */
@UtilityClass
public class SysConfigServiceImplFacility {
    /**
     * 校验系统参数键名唯一，编辑时允许沿用原键名。
     *
     * @param config 待保存的参数
     * @param existing 同键名的记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 键名已被其他记录占用
     */
    public void checkUnique(SysConfig config, SysConfig existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(config.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "参数'" + config.getConfigName() + "'失败，参数键名已存在");
        }
    }

    /**
     * 排除禁止删除的系统内置参数。
     *
     * @param configs 已锁定的待删除参数
     * @throws ServiceException 存在内置参数
     */
    public void checkRemovable(List<SysConfig> configs) {
        for (SysConfig config : configs) {
            if (UserConstants.YES.equals(config.getConfigType())) {
                throw new ServiceException("内置参数【" + config.getConfigKey() + "】不能删除 ");
            }
        }
    }

    /**
     * 为系统参数键名附加缓存前缀。
     *
     * @param configKey 业务参数键名
     * @return 完整的 Redis 键
     */
    public String getCacheKey(String configKey) {
        return CacheConstants.SYS_CONFIG_KEY + configKey;
    }
}
