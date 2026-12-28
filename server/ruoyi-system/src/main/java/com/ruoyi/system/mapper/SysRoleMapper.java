package com.ruoyi.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.enums.DeleteFlag;
import org.apache.ibatis.annotations.Param;

import java.util.Arrays;
import java.util.List;

/**
 * 查询角色和用户的授权关系，按版本维护角色配置。
 *
 * @author ruoyi
 */
public interface SysRoleMapper extends BaseMapper<SysRole> {
    /**
     * 按主键顺序锁定未删除的角色，供建立关联前核对。
     *
     * @param ids 待引用的角色编号列表
     * @return 实际锁定的角色编号
     */
    List<String> lockReferences(@Param("ids") List<String> ids);

    /**
     * 按条件查询当前数据范围内的角色。
     *
     * @param role 角色筛选条件
     * @param page 分页对象，传 null 时不分页
     * @return 匹配的角色列表
     */
    public List<SysRole> selectRoleList(@Param("query") SysRoleQueryPojo role, @Param("page") IPage<SysRole> page);

    /**
     * 按用户编号查询角色，供提取角色权限字符。
     *
     * @param userId 用户编号
     * @return 用户关联的未删除角色
     */
    public List<SysRole> selectRolePermissionByUserId(String userId);

    /**
     * 读取所有未删除的角色，包含停用角色。
     *
     * @return 角色列表
     */
    public List<SysRole> selectRoleAll();

    /**
     * 查询未删除用户已关联的角色编号。
     *
     * @param userId 用户编号
     * @return 供角色选择器回显的角色编号
     */
    public List<String> selectRoleListByUserId(String userId);

    /**
     * 按编号查询未删除的角色。
     *
     * @param roleId 角色编号
     * @return 角色信息，不存在时返回 null
     */
    public SysRole selectRoleById(String roleId);

    /**
     * 按用户名查询已关联的角色。
     *
     * @param userName 登录用户名
     * @return 用户关联的未删除角色
     */
    public List<SysRole> selectRolesByUserName(String userName);

    /**
     * 查找占用指定名称的未删除角色。
     *
     * @param roleName 待校验的角色名称
     * @return 同名角色，不存在时返回 null
     */
    public SysRole checkRoleNameUnique(String roleName);

    /**
     * 查找占用指定权限字符的未删除角色。
     *
     * @param roleKey 待校验的角色权限字符
     * @return 权限字符相同的角色，不存在时返回 null
     */
    public SysRole checkRoleKeyUnique(String roleKey);

    /**
     * 按编号和版本号更新角色并递增版本号。
     *
     * @param role 携带原版本号的角色变更信息
     * @return 更新的角色数，版本冲突时为零
     */
    public int updateRole(SysRole role);

    /**
     * 保存角色基本信息及初始权限配置。
     *
     * @param role 待新增的角色
     * @return 新增的角色数
     */
    public int insertRole(SysRole role);

    /**
     * 按编号逻辑删除角色。
     *
     * @param roleId 角色编号
     * @return 实际删除的角色数
     */
    default int deleteRoleById(String roleId) {
        return update(new SysRole(), Wrappers.<SysRole>lambdaUpdate()
                .eq(SysRole::getId, roleId)
                .set(SysRole::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysRole::getVersion, 1));
    }

    /**
     * 按编号批量逻辑删除角色。
     *
     * @param roleIds 角色编号数组
     * @return 实际删除的角色数
     */
    default int deleteRoleByIds(String[] roleIds) {
        return update(new SysRole(), Wrappers.<SysRole>lambdaUpdate()
                .in(SysRole::getId, Arrays.asList(roleIds))
                .set(SysRole::getDelFlag, DeleteFlag.DELETED.getValue())
                .setIncrBy(SysRole::getVersion, 1));
    }

    /**
     * 批量插入角色，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的角色列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(@Param("list") List<SysRole> list);

    /**
     * 按主键批量物理删除角色，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的角色主键列表，不能为空
     * @return 实际删除的记录数
     */
    int deleteByPrimaryKeyIn(List<String> list);

    /**
     * 按主键批量更新角色，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    int updateBatch(@Param("list") List<SysRole> list);

    /**
     * 批量新增角色，空值字段使用数据库列的默认值。
     *
     * @param list 非空的角色列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(@Param("list") List<SysRole> list);

    /**
     * 插入角色，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的角色
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdate(SysRole record);

    /**
     * 仅使用有值的字段插入角色，遇到重复键时更新相应字段。
     *
     * @param record 待写入的角色，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    int insertOnDuplicateUpdateSelective(SysRole record);
}
