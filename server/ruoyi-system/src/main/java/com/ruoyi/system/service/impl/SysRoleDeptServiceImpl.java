package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysRoleDept;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.service.ISysRoleDeptService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysRoleDeptServiceImpl extends ServiceImpl<SysRoleDeptMapper, SysRoleDept> implements ISysRoleDeptService {

    @Override
    public int batchInsertOrUpdate(List<SysRoleDept> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysRoleDept> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysRoleDept record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysRoleDept record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}

