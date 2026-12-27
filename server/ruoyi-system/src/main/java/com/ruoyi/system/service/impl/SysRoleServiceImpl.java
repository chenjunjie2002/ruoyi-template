package com.ruoyi.system.service.impl;

import cn.hutool.core.util.ArrayUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysRoleConverter;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysRoleDept;
import com.ruoyi.common.core.domain.entity.SysRoleMenu;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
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
import com.ruoyi.system.service.impl.facility.SysRoleServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

import static com.ruoyi.common.constant.ChangeLogConstants.*;

/**
 * 角色 业务层处理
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

    @Autowired
    private SysRoleDeptMapper roleDeptMapper;

    @Autowired
    private ISysUserOnlineService onlineService;

    @Autowired
    private SysDeptMapper deptMapper;

    @Autowired
    private SysMenuMapper menuMapper;

    /**
     * 根据条件分页查询角色数据
     *
     * @param role 角色信息
     * @return 角色数据集合信息
     */
    @Override
    @DataScope
    public List<SysRole> selectRoleList(SysRoleQueryPojo role) {
        return roleMapper.selectRoleList(role, null);
    }

    @Override
    @DataScope
    public IPage<SysRole> selectRoleList(SysRoleQueryPojo role, IPage<SysRole> page) {
        return page.setRecords(roleMapper.selectRoleList(role, page));
    }

    /**
     * 根据用户ID查询角色
     *
     * @param userId 用户ID
     * @return 角色列表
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
     * 根据用户ID查询权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    @Override
    public Set<String> selectRolePermissionByUserId(String userId) {
        List<SysRole> perms = roleMapper.selectRolePermissionByUserId(userId);
        Set<String> permsSet = new HashSet<String>();
        for (SysRole perm : perms) {
            if (UserConstants.ROLE_NORMAL.equals(perm.getStatus()) && !perm.isAdmin()) {
                permsSet.addAll(Arrays.asList(perm.getRoleKey().trim().split(",")));
            }
        }
        return permsSet;
    }

    /**
     * 查询所有角色
     *
     * @return 角色列表
     */
    @Override
    public List<SysRole> selectRoleAll() {
        return SpringUtils.getAopProxy(this).selectRoleList(new SysRoleQueryPojo());
    }

    /**
     * 根据用户ID获取角色选择框列表
     *
     * @param userId 用户ID
     * @return 选中角色ID列表
     */
    @Override
    public List<String> selectRoleListByUserId(String userId) {
        return roleMapper.selectRoleListByUserId(userId);
    }

    /**
     * 通过角色ID查询角色
     *
     * @param roleId 角色ID
     * @return 角色对象信息
     */
    @Override
    public SysRole selectRoleById(String roleId) {
        return roleMapper.selectRoleById(roleId);
    }

    /**
     * 校验角色是否有数据权限
     *
     * @param roleIds 角色id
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

    @Override
    public void checkRoleAssignment(String... roleIds) {
        if (ArrayUtil.isEmpty(roleIds)) {
            return;
        }
        checkRoleDataScope(roleIds);
        if (roleMapper.lockReferences(Arrays.asList(roleIds)).size() != roleIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 通过角色ID查询角色使用数量
     *
     * @param roleId 角色ID
     * @return 结果
     */
    @Override
    public int countUserRoleByRoleId(String roleId) {
        return userRoleMapper.countUserRoleByRoleId(roleId);
    }

    /**
     * 新增保存角色信息
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = CREATE, idField = SysRole.Fields.id, relations = SysRole.Fields.menuIds)
    public int insertRole(SysRole role) {
        SysRoleServiceImplFacility.checkNameUnique(role, roleMapper.checkRoleNameUnique(role.getRoleName()), true);
        SysRoleServiceImplFacility.checkKeyUnique(role, roleMapper.checkRoleKeyUnique(role.getRoleKey()), true);
        // 新增角色信息
        role.setId(IdWorker.getIdStr());
        roleMapper.insertRole(role);
        return insertRoleMenu(role);
    }

    /**
     * 修改保存角色信息
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = UPDATE, idField = SysRole.Fields.id, relations = SysRole.Fields.menuIds)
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
     * 修改角色状态
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = CHANGE_STATUS, idField = SysRole.Fields.id)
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
     * 修改数据权限信息
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = SCOPE, idField = SysRole.Fields.id, relations = SysRole.Fields.deptIds)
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
     * 新增角色菜单信息
     *
     * @param role 角色对象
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
     * 新增角色部门信息(数据权限)
     *
     * @param role 角色对象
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
     * 通过角色ID删除角色
     *
     * @param roleId 角色ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = DELETE, relations = {SysRole.Fields.menuIds, SysRole.Fields.deptIds})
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
     * 批量删除角色信息
     *
     * @param roleIds 需要删除的角色ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = DELETE, relations = {SysRole.Fields.menuIds, SysRole.Fields.deptIds})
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
     * 取消授权用户角色
     *
     * @param userRole 用户和角色关联信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = REVOKE, objectType = USER, idField = SysUserRole.Fields.sysUserId,
            relations = SysUser.Fields.roleIds)
    public int deleteAuthUser(SysUserRole userRole) {
        updateUserVersions(userRole.getSysUserId());
        if (userRoleMapper.deleteUserRoleInfo(userRole) != 1) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return 1;
    }

    /**
     * 批量取消授权用户角色
     *
     * @param roleId  角色ID
     * @param userIds 需要取消授权的用户数据ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = REVOKE, objectType = USER, relations = SysUser.Fields.roleIds, idArgument = 1)
    public int deleteAuthUsers(String roleId, String[] userIds) {
        updateUserVersions(userIds);
        int rows = userRoleMapper.deleteUserRoleInfos(roleId, userIds);
        if (rows != userIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        return rows;
    }

    /**
     * 批量选择授权用户角色
     *
     * @param roleId  角色ID
     * @param userIds 需要授权的用户数据ID
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = GRANT, objectType = USER, relations = SysUser.Fields.roleIds, idArgument = 1)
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

    // 角色页只增减单个角色。同步递增用户版本，阻止旧表单覆盖完整的授权集合。
    private void updateUserVersions(String... userIds) {
        if (ArrayUtil.isEmpty(userIds) || userMapper.update(new SysUser(), Wrappers.<SysUser>lambdaUpdate()
                .in(SysUser::getId, Arrays.asList(userIds))
                .setIncrBy(SysUser::getVersion, 1)) != userIds.length) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
        onlineService.invalidatePermissionsAfterCommit();
    }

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

    @Override
    public int batchInsertOrUpdate(List<SysRole> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysRole> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysRole> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysRole record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysRole record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public SysRoleDetailVo detail(String roleId) {
        checkRoleDataScope(roleId);
        return SysRoleConverter.sysRoleToSysRoleDetailVo(selectRoleById(roleId));
    }
}
