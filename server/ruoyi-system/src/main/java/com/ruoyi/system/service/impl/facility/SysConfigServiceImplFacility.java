package com.ruoyi.system.service.impl.facility;

import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysConfigServiceImplFacility {
    public void checkUnique(SysConfig config, SysConfig existing, boolean create) {
        if (existing != null && (create || !existing.getConfigId().equals(config.getConfigId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "参数'" + config.getConfigName() + "'失败，参数键名已存在");
        }
    }

    public void checkRemovable(List<SysConfig> configs) {
        for (SysConfig config : configs) {
            if (UserConstants.YES.equals(config.getConfigType())) {
                throw new ServiceException("内置参数【" + config.getConfigKey() + "】不能删除 ");
            }
        }
    }

    public String getCacheKey(String configKey) {
        return CacheConstants.SYS_CONFIG_KEY + configKey;
    }
}
