package com.ruoyi.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysUserPost;

import java.util.List;

public interface ISysUserPostService extends IService<SysUserPost> {
    int batchInsertOrUpdate(List<SysUserPost> list);

    int batchInsertSelectiveUseDefaultForNull(List<SysUserPost> list);

    int insertOnDuplicateUpdate(SysUserPost record);

    int insertOnDuplicateUpdateSelective(SysUserPost record);

}

