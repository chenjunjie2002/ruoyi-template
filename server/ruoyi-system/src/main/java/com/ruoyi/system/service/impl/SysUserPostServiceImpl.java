package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.system.mapper.SysUserPostMapper;
import com.ruoyi.system.service.ISysUserPostService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysUserPostServiceImpl extends ServiceImpl<SysUserPostMapper, SysUserPost> implements ISysUserPostService {

    @Override
    public int batchInsertOrUpdate(List<SysUserPost> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUserPost> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysUserPost record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysUserPost record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}

