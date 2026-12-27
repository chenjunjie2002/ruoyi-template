package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysUserRoleService;
import org.springframework.stereotype.Service;

import java.util.List;

/** 提供用户与角色关联的批量写入操作。 */
@Service
public class SysUserRoleServiceImpl extends ServiceImpl<SysUserRoleMapper, SysUserRole> implements ISysUserRoleService {

    /**
     * 批量插入用户与角色关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户与角色关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysUserRole> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 批量新增用户与角色关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户与角色关联列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUserRole> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入用户与角色关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的用户与角色关联
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysUserRole record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入用户与角色关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的用户与角色关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysUserRole record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}

