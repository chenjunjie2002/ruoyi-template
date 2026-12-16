package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.system.domain.SysUserRole;

import java.util.List;

public interface ISysUserRoleService extends IService<SysUserRole> {
    int batchInsertOrUpdate(List<SysUserRole> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysUserRole> list);

    int insertOnDuplicateUpdate(SysUserRole record);

    int insertOnDuplicateUpdateSelective(SysUserRole record);

}

