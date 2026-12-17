package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysRoleDept;

import java.util.List;

public interface ISysRoleDeptService extends IService<SysRoleDept> {
    int batchInsertOrUpdate(List<SysRoleDept> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysRoleDept> list);

    int insertOnDuplicateUpdate(SysRoleDept record);

    int insertOnDuplicateUpdateSelective(SysRoleDept record);

}

