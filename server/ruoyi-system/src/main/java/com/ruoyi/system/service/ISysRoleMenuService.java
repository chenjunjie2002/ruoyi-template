package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysRoleMenu;

import java.util.List;

public interface ISysRoleMenuService extends IService<SysRoleMenu> {
    int batchInsertOrUpdate(List<SysRoleMenu> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysRoleMenu> list);

    int insertOnDuplicateUpdate(SysRoleMenu record);

    int insertOnDuplicateUpdateSelective(SysRoleMenu record);

}

