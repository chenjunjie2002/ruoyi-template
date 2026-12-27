package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 维护角色与菜单的授权关系，查询菜单是否仍被引用。
 *
 * @author ruoyi
 */
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
    /**
     * 统计指定菜单仍被角色授权引用的次数。
     *
     * @param menuId 菜单编号
     * @return 未删除的角色与菜单关联数
     */
    public int checkMenuExistRole(String menuId);

    /**
     * 逻辑删除单个角色的全部菜单授权。
     *
     * @param roleId 角色编号
     * @return 移除的关联数
     */
    public int deleteRoleMenuByRoleId(String roleId);

    /**
     * 批量逻辑删除指定角色的菜单授权。
     *
     * @param ids 角色编号数组
     * @return 移除的关联数
     */
    public int deleteRoleMenu(@Param("ids") String[] ids);

    /**
     * 批量登记角色的菜单授权，恢复已删除的相同关联。
     *
     * @param roleMenuList 角色与菜单关联列表
     * @return 数据库返回的受影响行数
     */
    public int batchRoleMenu(List<SysRoleMenu> roleMenuList);

    /**
     * 批量插入角色与菜单关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的角色与菜单关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysRoleMenu> list);

    /**
     * 批量新增角色与菜单关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的角色与菜单关联列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysRoleMenu> list);

    /**
     * 插入角色与菜单关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的角色与菜单关联
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysRoleMenu record);

    /**
     * 仅使用有值的字段插入角色与菜单关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的角色与菜单关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysRoleMenu record);
}
