package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 维护用户与角色的授权关系，支持按用户或角色撤销授权。
 *
 * @author ruoyi
 */
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
    /**
     * 逻辑删除单个用户的全部角色授权。
     *
     * @param userId 用户编号
     * @return 移除的关联数
     */
    public int deleteUserRoleByUserId(String userId);

    /**
     * 批量逻辑删除指定用户的角色授权。
     *
     * @param ids 用户编号数组
     * @return 移除的关联数
     */
    public int deleteUserRole(@Param("ids") String[] ids);

    /**
     * 统计指定角色仍被用户引用的次数。
     *
     * @param roleId 角色编号
     * @return 未删除的用户与角色关联数
     */
    public int countUserRoleByRoleId(String roleId);

    /**
     * 批量授予用户角色，恢复已删除的相同关联。
     *
     * @param userRoleList 用户与角色关联列表
     * @return 数据库返回的受影响行数
     */
    public int batchUserRole(List<SysUserRole> userRoleList);

    /**
     * 移除指定用户的单个角色授权，保留其他角色。
     *
     * @param userRole 待移除的用户与角色关联
     * @return 实际移除的关联数
     */
    public int deleteUserRoleInfo(SysUserRole userRole);

    /**
     * 批量移除一组用户的指定角色，保留其他角色。
     *
     * @param roleId 待移除的角色编号
     * @param userIds 用户编号数组
     * @return 实际移除的关联数
     */
    public int deleteUserRoleInfos(@Param("roleId") String roleId, @Param("userIds") String[] userIds);

    /**
     * 批量插入用户与角色关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的用户与角色关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysUserRole> list);

    /**
     * 批量新增用户与角色关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的用户与角色关联列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysUserRole> list);

    /**
     * 插入用户与角色关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的用户与角色关联
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysUserRole record);

    /**
     * 仅使用有值的字段插入用户与角色关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的用户与角色关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysUserRole record);
}
