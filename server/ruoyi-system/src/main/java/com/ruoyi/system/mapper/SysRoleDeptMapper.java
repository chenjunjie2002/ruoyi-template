package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.common.core.domain.entity.SysRoleDept;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 维护角色的数据权限部门，查询部门是否仍被引用。
 *
 * @author ruoyi
 */
public interface SysRoleDeptMapper extends BaseMapper<SysRoleDept> {
    /**
     * 逻辑删除单个角色的全部部门授权。
     *
     * @param roleId 角色编号
     * @return 移除的关联数
     */
    public int deleteRoleDeptByRoleId(String roleId);

    /**
     * 批量逻辑删除指定角色的部门授权。
     *
     * @param ids 角色编号数组
     * @return 移除的关联数
     */
    public int deleteRoleDept(@Param("ids") String[] ids);

    /**
     * 统计指定部门仍被角色数据权限引用的次数。
     *
     * @param deptId 部门编号
     * @return 未删除的角色与部门关联数
     */
    public int selectCountRoleDeptByDeptId(String deptId);

    /**
     * 批量登记角色的部门授权，恢复已删除的相同关联。
     *
     * @param roleDeptList 角色与部门关联列表
     * @return 数据库返回的受影响行数
     */
    public int batchRoleDept(List<SysRoleDept> roleDeptList);

    /**
     * 批量插入角色与部门关联，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的角色与部门关联列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysRoleDept> list);

    /**
     * 批量新增角色与部门关联，空值字段使用数据库列的默认值。
     *
     * @param list 非空的角色与部门关联列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysRoleDept> list);

    /**
     * 插入角色与部门关联，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的角色与部门关联
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysRoleDept record);

    /**
     * 仅使用有值的字段插入角色与部门关联，遇到重复键时更新相应字段。
     *
     * @param record 待写入的角色与部门关联，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysRoleDept record);
}
