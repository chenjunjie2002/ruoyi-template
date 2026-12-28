package com.ruoyi.system.service.impl;

import cn.hutool.core.util.ArrayUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.core.domain.converter.SysRoleConverter;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysRoleDept;
import com.ruoyi.common.core.domain.entity.SysRoleMenu;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysDeptMapper;
import com.ruoyi.system.mapper.SysMenuMapper;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserOnlineService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.facility.SysRoleServiceImplFacility;
import com.ruoyi.system.service.impl.facility.SysUserServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 管理角色、菜单授权、数据权限及用户分配。
 *
 * @author ruoyi
 */
@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements ISysRoleService {
    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysRoleMenuMapper roleMenuMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;

    @Autowired
    private SysUserMapper userMapper;

    /** 用户管理同样依赖角色授权校验，延迟获取用户服务以复用批量数据范围检查。 */
    @Lazy
    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysRoleDeptMapper roleDeptMapper;

    @Autowired
    private ISysUserOnlineService onlineService;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private SysMenuMapper menuMapper;

    /**
     * 按条件查询当前数据范围内的全部角色，用于导出等不分页的场景。
     *
     * @param role 角色筛选条件
     * @return 匹配的角色列表
     */
    @Override
    @DataScope
    public List<SysRole> selectRoleList(SysRoleQueryPojo role) {
        return roleMapper.selectRoleList(role, null);
    }

    /**
     * 分页查询当前数据范围内的角色。
     *
     * @param role 角色筛选条件
     * @param page 请求页码和每页条数
     * @return 填入角色列表和总数的分页对象
     */
    @Override
    @DataScope
    public IPage<SysRole> selectRoleList(SysRoleQueryPojo role, IPage<SysRole> page) {
        return page.setRecords(roleMapper.selectRoleList(role, page));
    }

    /**
     * 读取当前数据范围内的角色，并标记用户已获得的角色。
     *
     * @param userId 待查询授权的用户编号
     * @return 带选中标记的角色列表
     */
    @Override
    public List<SysRole> selectRolesByUserId(String userId) {
        Set<String> granted = roleMapper.selectRolePermissionByUserId(userId).stream()
                .map(SysRole::getId).collect(Collectors.toSet());
        List<SysRole> roles = selectRoleAll();
        roles.forEach((SysRole role) -> role.setFlag(granted.contains(role.getId())));
        return roles;
    }

    /**
     * 提取用户已启用的非管理员角色权限字符并拆分逗号分隔的值。
     *
     * @param userId 用户编号
     * @return 去重后的角色权限字符集合
     */
    @Override
    public Set<String> selectRolePermissionByUserId(String userId) {
        List<SysRole> perms = roleMapper.selectRolePermissionByUserId(userId);
        Set<String> permsSet = new HashSet<String>();
        for (SysRole perm : perms) {
            if (EnableStatus.NORMAL.getValue().equals(perm.getStatus()) && !perm.isAdmin()) {
                permsSet.addAll(Arrays.asList(perm.getRoleKey().trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 查询当前数据范围内的所有角色。
     *
     * @return 当前操作人可见的角色列表
     */
    @Override
    public List<SysRole> selectRoleAll() {
        return SpringUtils.getAopProxy(this).selectRoleList(new SysRoleQueryPojo());
    }

    /**
     * 读取用户已分配的角色编号。
     *
     * @param userId 用户编号
     * @return 用于角色选择器回显的角色编号列表
     */
    @Override
    public List<String> selectRoleListByUserId(String userId) {
        return roleMapper.selectRoleListByUserId(userId);
    }

    /**
     * 按编号读取角色资料。
     *
     * @param roleId 角色编号
     * @return 角色信息，不存在时返回 null
     */
    @Override
    public SysRole selectRoleById(String roleId) {
        return roleMapper.selectRoleById(roleId);
    }

    /**
     * 校验所选角色是否全部处于当前用户的数据范围内，管理员免检。
     *
     * @param roleIds 待校验的角色编号
     */
    @Override
    public void checkRoleDataScope(String... roleIds) {
        if (SecurityUtils.isAdmin() || ArrayUtil.isEmpty(roleIds)) {
            return;
        }
        List<String> ids = Arrays.stream(roleIds).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        SysRoleQueryPojo query = new SysRoleQueryPojo().setScopeIds(ids);
        List<SysRole> visible = SpringUtils.getAopProxy(this).selectRoleList(query);
        SysRoleServiceImplFacility.checkDataScope(ids, visible);
    }

    /**
     * 校验角色数据权限并锁定全部角色，避免授权时引用已删除的角色。
     *
     * @param roleIds 待分配的角色编号
     * @throws ServiceException 指定了内置角色、不可见或已删除的角色
     */
    @Override
    public void checkRoleAssignment(String... roleIds) {
        if (ArrayUtil.isEmpty(roleIds)) {
            return;
        }
        SysRoleServiceImplFacility.checkAllowed(roleIds);
        checkRoleDataScope(roleIds);
        if (roleMapper.lockReferences(Arrays.asList(roleIds)).size() != roleIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 统计指定角色仍然有效的用户授权。
     *
     * @param roleId 角色编号
     * @return 已获该角色的用户数
     */
    @Override
    public int countUserRoleByRoleId(String roleId) {
        return userRoleMapper.countUserRoleByRoleId(roleId);
    }

    /**
     * 校验角色名称和权限字符后新增角色并写入菜单授权。
     *
     * @param role 角色配置及所选菜单编号
     * @return 写入菜单关联的受影响行数，未选择菜单时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.ROLE, action = ChangeAction.CREATE,
            idField = SysRole.Fields.id, relations = SysRole.Fields.menuIds)
    public int insertRole(SysRole role) {
        SysRoleServiceImplFacility.checkNameUnique(role, roleMapper.checkRoleNameUnique(role.getRoleName()), true);
        SysRoleServiceImplFacility.checkKeyUnique(role, roleMapper.checkRoleKeyUnique(role.getRoleKey()), true);
        // 新增角色信息
        role.setId(IdWorker.getIdStr());
        roleMapper.insertRole(role);
        return insertRoleMenu(role);
    }

    /**
     * 校验角色权限和版本，更新角色并整体替换菜单授权，提交后使权限缓存失效。
     *
     * @param role 包含原版本号及完整菜单编号集合的角色
     * @return 写入菜单关联的受影响行数，未选择菜单时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.ROLE, action = ChangeAction.UPDATE,
            idField = SysRole.Fields.id, relations = SysRole.Fields.menuIds)
    public int updateRole(SysRole role) {
        SysRoleServiceImplFacility.checkAllowed(role.getId());
        checkRoleDataScope(role.getId());
        SysRoleServiceImplFacility.checkNameUnique(role, roleMapper.checkRoleNameUnique(role.getRoleName()), false);
        SysRoleServiceImplFacility.checkKeyUnique(role, roleMapper.checkRoleKeyUnique(role.getRoleKey()), false);
        // 修改角色信息
        SysRoleServiceImplFacility.requireUpdated(role, roleMapper.updateRole(role));
        // 删除角色与菜单关联
        roleMenuMapper.deleteRoleMenuByRoleId(role.getId());
        onlineService.invalidatePermissionsAfterCommit();
        return insertRoleMenu(role);
    }

    /**
     * 校验权限后按版本调整角色启停状态，提交后使权限缓存失效。
     *
     * @param role 角色编号、原版本号和目标状态
     * @return 更新成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.ROLE, action = ChangeAction.CHANGE_STATUS,
            idField = SysRole.Fields.id)
    public int updateRoleStatus(SysRole role) {
        SysRoleServiceImplFacility.checkAllowed(role.getId());
        checkRoleDataScope(role.getId());
        SysRole patch = new SysRole(role.getId());
        patch.setVersion(role.getVersion());
        patch.setStatus(role.getStatus());
        if (roleMapper.updateRole(patch) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        onlineService.invalidatePermissionsAfterCommit();
        return 1;
    }

    /**
     * 更新角色的数据范围和部门勾选策略，整体替换授权部门。
     *
     * @param role 角色编号、原版本号、范围配置和完整部门编号集合
     * @return 写入部门关联的受影响行数，未选择部门时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.ROLE, action = ChangeAction.SCOPE,
            idField = SysRole.Fields.id, relations = SysRole.Fields.deptIds)
    public int authDataScope(SysRole role) {
        SysRoleServiceImplFacility.checkAllowed(role.getId());
        checkRoleDataScope(role.getId());
        SysRole patch = new SysRole(role.getId());
        patch.setVersion(role.getVersion());
        patch.setDataScope(role.getDataScope());
        patch.setDeptCheckStrictly(role.getDeptCheckStrictly());
        SysRoleServiceImplFacility.requireUpdated(role, roleMapper.updateRole(patch));
        // 删除角色与部门关联
        roleDeptMapper.deleteRoleDeptByRoleId(role.getId());
        onlineService.invalidatePermissionsAfterCommit();
        // 新增角色和部门信息（数据权限）
        return insertRoleDept(role);
    }

    /**
     * 锁定所选菜单并批量建立角色与菜单的关联。
     *
     * @param role 包含角色编号和菜单编号数组的角色
     * @return 写入关联的受影响行数，未选择菜单时返回 1
     */
    public int insertRoleMenu(SysRole role) {
        if (role.getMenuIds().length > 0
                && menuMapper.lockReferences(Arrays.asList(role.getMenuIds())).size() != role.getMenuIds().length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        int rows = 1;
        // 新增角色与菜单关联
        List<SysRoleMenu> list = new ArrayList<SysRoleMenu>();
        for (String menuId : role.getMenuIds()) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setSysRoleId(role.getId());
            rm.setSysMenuId(menuId);
            list.add(rm);
        }
        if (list.size() > 0) {
            rows = roleMenuMapper.batchRoleMenu(list);
        }
        return rows;
    }

    /**
     * 锁定所选部门并批量建立角色与部门的关联。
     *
     * @param role 包含角色编号和部门编号数组的角色
     * @return 写入关联的受影响行数，未选择部门时返回 1
     */
    public int insertRoleDept(SysRole role) {
        if (role.getDeptIds().length > 0
                && deptMapper.lockReferences(Arrays.asList(role.getDeptIds())).size() != role.getDeptIds().length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        int rows = 1;
        // 新增角色与部门（数据权限）管理
        List<SysRoleDept> list = new ArrayList<SysRoleDept>();
        for (String deptId : role.getDeptIds()) {
            SysRoleDept rd = new SysRoleDept();
            rd.setSysRoleId(role.getId());
            rd.setSysDeptId(deptId);
            list.add(rd);
        }
        if (list.size() > 0) {
            rows = roleDeptMapper.batchRoleDept(list);
        }
        return rows;
    }

    /**
     * 校验数据权限和分配情况后删除角色及其菜单、部门授权。
     *
     * @param roleId 角色编号
     * @return 删除成功时返回 1
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.ROLE, action = ChangeAction.DELETE,
            relations = {SysRole.Fields.menuIds, SysRole.Fields.deptIds})
    public int deleteRoleById(String roleId) {
        checkRemovableRoles(roleId);
        // 删除角色与菜单关联
        roleMenuMapper.deleteRoleMenuByRoleId(roleId);
        // 删除角色与部门关联
        roleDeptMapper.deleteRoleDeptByRoleId(roleId);
        if (roleMapper.deleteRoleById(roleId) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 批量删除允许操作且未分配给用户的角色，同步移除菜单和部门授权。
     *
     * @param roleIds 角色编号数组
     * @return 实际删除的角色数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.ROLE, action = ChangeAction.DELETE,
            relations = {SysRole.Fields.menuIds, SysRole.Fields.deptIds})
    public int deleteRoleByIds(String[] roleIds) {
        checkRemovableRoles(roleIds);
        // 删除角色与菜单关联
        roleMenuMapper.deleteRoleMenu(roleIds);
        // 删除角色与部门关联
        roleDeptMapper.deleteRoleDept(roleIds);
        if (roleMapper.deleteRoleByIds(roleIds) != roleIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return roleIds.length;
    }

    /**
     * 取消一个用户的指定角色并递增用户版本，保留其他授权。
     *
     * @param userRole 待移除的用户与角色关联
     * @return 取消成功时返回 1
     * @throws ServiceException 角色或用户不可操作，或授权已失效
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.USER, action = ChangeAction.REVOKE,
            idField = SysUserRole.Fields.sysUserId,
            relations = SysUser.Fields.roleIds)
    public int deleteAuthUser(SysUserRole userRole) {
        checkRoleAssignment(userRole.getSysRoleId());
        updateUserVersions(userRole.getSysUserId());
        if (userRoleMapper.deleteUserRoleInfo(userRole) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 批量取消指定角色并递增用户版本，任一授权未移除时回滚。
     *
     * @param roleId 待取消的角色编号
     * @param userIds 用户编号数组
     * @return 实际移除的用户与角色关联数
     * @throws ServiceException 角色或用户不可操作，或部分授权已失效
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.USER, action = ChangeAction.REVOKE,
            relations = SysUser.Fields.roleIds, idArgument = 1)
    public int deleteAuthUsers(String roleId, String[] userIds) {
        checkRoleAssignment(roleId);
        updateUserVersions(userIds);
        int rows = userRoleMapper.deleteUserRoleInfos(roleId, userIds);
        if (rows != userIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return rows;
    }

    /**
     * 校验并锁定角色后批量授权，保留用户的其他角色并递增用户版本。
     *
     * @param roleId 待授予的角色编号
     * @param userIds 用户编号数组
     * @return 写入用户与角色关联的受影响行数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ChangeSource.ROLE, objectType = ChangeObjectType.USER, action = ChangeAction.GRANT,
            relations = SysUser.Fields.roleIds, idArgument = 1)
    public int insertAuthUsers(String roleId, String[] userIds) {
        checkRoleAssignment(roleId);
        updateUserVersions(userIds);
        // 新增用户与角色管理
        List<SysUserRole> list = new ArrayList<SysUserRole>();
        for (String userId : userIds) {
            SysUserRole ur = new SysUserRole();
            ur.setSysUserId(userId);
            ur.setSysRoleId(roleId);
            list.add(ur);
        }
        return userRoleMapper.batchUserRole(list);
    }

    /**
     * 角色页增减单个角色时同步递增用户版本，阻止旧表单覆盖完整的授权集合，提交后使权限缓存失效。
     *
     * @param userIds 本次授权发生变化的用户编号
     * @throws ServiceException 目标包含内置管理员、不可见或已删除的用户
     */
    private void updateUserVersions(String... userIds) {
        SysUserServiceImplFacility.checkAllowed(userIds);
        userService.checkUserDataScope(userIds);
        if (userMapper.update(new SysUser(), Wrappers.<SysUser>lambdaUpdate()
                .in(SysUser::getId, Arrays.asList(userIds))
                .setIncrBy(SysUser::getVersion, 1)) != userIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        onlineService.invalidatePermissionsAfterCommit();
    }

    /**
     * 校验角色允许删除、在当前数据范围内且未分配给用户。
     *
     * @param roleIds 待删除的角色编号
     */
    private void checkRemovableRoles(String... roleIds) {
        SysRoleServiceImplFacility.checkAllowed(roleIds);
        checkRoleDataScope(roleIds);
        List<SysUserRole> assigned = new LambdaQueryChainWrapper<SysUserRole>(userRoleMapper).select(SysUserRole::getSysRoleId)
                .in(SysUserRole::getSysRoleId, Arrays.asList(roleIds)).groupBy(SysUserRole::getSysRoleId).list();
        if (!assigned.isEmpty()) {
            Set<String> used = assigned.stream().map(SysUserRole::getSysRoleId).collect(Collectors.toSet());
            String id = Arrays.stream(roleIds).filter(used::contains).findFirst().orElseThrow();
            SysRole role = getById(id);
            SysRoleServiceImplFacility.checkRemovable(role == null ? id : role.getRoleName());
        }
    }

    /**
     * 批量插入角色，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的角色列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysRole> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除角色，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的角色主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新角色，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysRole> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增角色，空值字段使用数据库列的默认值。
     *
     * @param list 非空的角色列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysRole> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入角色，遇到重复键时更新已存在的记录。
     *
     * @param record 待写入的角色
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysRole record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入角色，遇到重复键时更新相应字段。
     *
     * @param record 待写入的角色，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysRole record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 校验角色数据权限并组装编辑详情。
     *
     * @param roleId 角色编号
     * @return 角色编辑资料
     */
    @Override
    public SysRoleDetailVo detail(String roleId) {
        checkRoleDataScope(roleId);
        return SysRoleConverter.sysRoleToSysRoleDetailVo(selectRoleById(roleId));
    }
}
