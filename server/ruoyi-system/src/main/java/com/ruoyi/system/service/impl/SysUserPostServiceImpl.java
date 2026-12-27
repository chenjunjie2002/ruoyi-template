package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysUserPost;
import com.ruoyi.system.mapper.SysUserPostMapper;
import com.ruoyi.system.service.ISysUserPostService;
import org.springframework.stereotype.Service;

import java.util.List;

/** 提供用户与岗位关联的批量写入操作。 */
@Service
public class SysUserPostServiceImpl extends ServiceImpl<SysUserPostMapper, SysUserPost> implements ISysUserPostService {

    /**
     * 批量插入用户与岗位关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户与岗位关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysUserPost> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 批量新增用户与岗位关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户与岗位关联列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUserPost> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入用户与岗位关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的用户与岗位关联
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysUserPost record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入用户与岗位关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的用户与岗位关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysUserPost record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}

