package com.ruoyi.system.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;

import java.util.List;
import java.util.Set;

/**
 * 管理角色、菜单授权、数据权限及用户分配。
 *
 * @author ruoyi
 */
public interface ISysRoleService extends IService<SysRole> {
    /**
     * 按条件查询当前数据范围内的全部角色，用于导出等不分页的场景。
     *
     * @param role 角色筛选条件
     * @return 匹配的角色列表
     */
    public List<SysRole> selectRoleList(SysRoleQueryPojo role);

    /**
     * 分页查询当前数据范围内的角色。
     *
     * @param role 角色筛选条件
     * @param page 请求页码和每页条数
     * @return 填入角色列表和总数的分页对象
     */
    public IPage<SysRole> selectRoleList(SysRoleQueryPojo role, IPage<SysRole> page);

    /**
     * 读取当前数据范围内的角色，并标记用户已获得的角色。
     *
     * @param userId 待查询授权的用户编号
     * @return 带选中标记的角色列表
     */
    public List<SysRole> selectRolesByUserId(String userId);

    /**
     * 提取用户已启用的非管理员角色权限字符并拆分逗号分隔的值。
     *
     * @param userId 用户编号
     * @return 去重后的角色权限字符集合
     */
    public Set<String> selectRolePermissionByUserId(String userId);

    /**
     * 查询当前数据范围内的所有角色。
     *
     * @return 当前操作人可见的角色列表
     */
    public List<SysRole> selectRoleAll();

    /**
     * 读取用户已分配的角色编号。
     *
     * @param userId 用户编号
     * @return 用于角色选择器回显的角色编号列表
     */
    public List<String> selectRoleListByUserId(String userId);

    /**
     * 按编号读取角色资料。
     *
     * @param roleId 角色编号
     * @return 角色信息，不存在时返回 null
     */
    public SysRole selectRoleById(String roleId);

    /**
     * 校验所选角色是否全部处于当前用户的数据范围内，管理员免检。
     *
     * @param roleIds 待校验的角色编号
     */
    public void checkRoleDataScope(String... roleIds);

    /**
     * 校验角色数据权限并锁定全部角色，避免授权时引用已删除的角色。
     *
     * @param roleIds 待分配的角色编号
     */
    void checkRoleAssignment(String... roleIds);

    /**
     * 统计指定角色仍然有效的用户授权。
     *
     * @param roleId 角色编号
     * @return 已获该角色的用户数
     */
    public int countUserRoleByRoleId(String roleId);

    /**
     * 校验角色名称和权限字符后新增角色并写入菜单授权。
     *
     * @param role 角色配置及所选菜单编号
     * @return 写入菜单关联的受影响行数，未选择菜单时返回 1
     */
    public int insertRole(SysRole role);

    /**
     * 校验角色权限和版本，更新角色并整体替换菜单授权，提交后使权限缓存失效。
     *
     * @param role 包含原版本号及完整菜单编号集合的角色
     * @return 写入菜单关联的受影响行数，未选择菜单时返回 1
     */
    public int updateRole(SysRole role);

    /**
     * 校验权限后按版本调整角色启停状态，提交后使权限缓存失效。
     *
     * @param role 角色编号、原版本号和目标状态
     * @return 更新成功时返回 1
     */
    public int updateRoleStatus(SysRole role);

    /**
     * 更新角色的数据范围和部门勾选策略，整体替换授权部门。
     *
     * @param role 角色编号、原版本号、范围配置和完整部门编号集合
     * @return 写入部门关联的受影响行数，未选择部门时返回 1
     */
    public int authDataScope(SysRole role);

    /**
     * 校验数据权限和分配情况后删除角色及其菜单、部门授权。
     *
     * @param roleId 角色编号
     * @return 删除成功时返回 1
     */
    public int deleteRoleById(String roleId);

    /**
     * 批量删除允许操作且未分配给用户的角色，同步移除菜单和部门授权。
     *
     * @param roleIds 角色编号数组
     * @return 实际删除的角色数
     */
    public int deleteRoleByIds(String[] roleIds);

    /**
     * 取消一个用户的指定角色并递增用户版本，保留其他授权。
     *
     * @param userRole 待移除的用户与角色关联
     * @return 取消成功时返回 1
     */
    public int deleteAuthUser(SysUserRole userRole);

    /**
     * 批量取消指定角色并递增用户版本，任一授权未移除时回滚。
     *
     * @param roleId 待取消的角色编号
     * @param userIds 用户编号数组
     * @return 实际移除的用户与角色关联数
     */
    public int deleteAuthUsers(String roleId, String[] userIds);

    /**
     * 校验并锁定角色后批量授权，保留用户的其他角色并递增用户版本。
     *
     * @param roleId 待授予的角色编号
     * @param userIds 用户编号数组
     * @return 写入用户与角色关联的受影响行数
     */
    public int insertAuthUsers(String roleId, String[] userIds);

    /**
     * 批量插入角色，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的角色列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    int batchInsertOrUpdate(List<SysRole> list);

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
    int updateBatch(List<SysRole> list);

    /**
     * 批量新增角色，空值字段使用数据库列的默认值。
     *
     * @param list 非空的角色列表
     * @return 数据库返回的受影响行数
     */
    int batchInsertSelectiveUseDefaultForNull(List<SysRole> list);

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

    /**
     * 校验角色数据权限并组装编辑详情。
     *
     * @param roleId 角色编号
     * @return 角色编辑资料
     */
    SysRoleDetailVo detail(String roleId);
}
