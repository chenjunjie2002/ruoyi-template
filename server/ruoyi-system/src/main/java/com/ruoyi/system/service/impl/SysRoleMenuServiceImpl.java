package com.ruoyi.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.core.domain.entity.SysRoleMenu;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.service.ISysRoleMenuService;
import org.springframework.stereotype.Service;

import java.util.List;

/** 提供角色与菜单关联的批量写入操作。 */
@Service
public class SysRoleMenuServiceImpl extends ServiceImpl<SysRoleMenuMapper, SysRoleMenu> implements ISysRoleMenuService {

    /**
     * 批量插入角色与菜单关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的角色与菜单关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysRoleMenu> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 批量新增角色与菜单关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的角色与菜单关联列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysRoleMenu> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入角色与菜单关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的角色与菜单关联
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysRoleMenu record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入角色与菜单关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的角色与菜单关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysRoleMenu record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }
}

