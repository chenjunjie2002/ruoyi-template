package com.ruoyi.system.service.impl;

import cn.hutool.core.util.ArrayUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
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
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysRoleDeptMapper;
import com.ruoyi.system.mapper.SysRoleMapper;
import com.ruoyi.system.mapper.SysRoleMenuMapper;
import com.ruoyi.system.mapper.SysUserRoleMapper;
import com.ruoyi.system.service.ISysRoleService;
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
    private SysRoleDeptMapper roleDeptMapper;

    /**
     * 根据条件分页查询角色数据
     *
     * @param role 角色信息
     * @return 角色数据集合信息
     */
    @Override
    @DataScope(deptAlias = "d")
    public List<SysRole> selectRoleList(SysRole role) {
        return roleMapper.selectRoleList(role);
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
                .map(SysRole::getRoleId).collect(Collectors.toSet());
        List<SysRole> roles = selectRoleAll();
        roles.forEach(role -> role.setFlag(granted.contains(role.getRoleId())));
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
        Set<String> permsSet = new HashSet<>();
        for (SysRole perm : perms) {
            if (StringUtils.isNotNull(perm)) {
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
        return SpringUtils.getAopProxy(this).selectRoleList(new SysRole());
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
        SysRole query = new SysRole().setScopeIds(ids);
        List<SysRole> visible = SpringUtils.getAopProxy(this).selectRoleList(query);
        SysRoleServiceImplFacility.checkDataScope(ids, visible);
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
    @ChangeAudit(source = ROLE, action = CREATE, idField = SysRole.Fields.roleId, relations = SysRole.Fields.menuIds)
    public int insertRole(SysRole role) {
        SysRoleServiceImplFacility.checkNameUnique(role, roleMapper.checkRoleNameUnique(role.getRoleName()), true);
        SysRoleServiceImplFacility.checkKeyUnique(role, roleMapper.checkRoleKeyUnique(role.getRoleKey()), true);
        // 新增角色信息
        role.setRoleId(IdWorker.getIdStr());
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
    @ChangeAudit(source = ROLE, action = UPDATE, idField = SysRole.Fields.roleId, relations = SysRole.Fields.menuIds)
    public int updateRole(SysRole role) {
        SysRoleServiceImplFacility.checkAllowed(role.getRoleId());
        checkRoleDataScope(role.getRoleId());
        SysRoleServiceImplFacility.checkNameUnique(role, roleMapper.checkRoleNameUnique(role.getRoleName()), false);
        SysRoleServiceImplFacility.checkKeyUnique(role, roleMapper.checkRoleKeyUnique(role.getRoleKey()), false);
        // 修改角色信息
        SysRoleServiceImplFacility.requireUpdated(role, roleMapper.updateRole(role));
        // 删除角色与菜单关联
        roleMenuMapper.deleteRoleMenuByRoleId(role.getRoleId());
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
    @ChangeAudit(source = ROLE, action = CHANGE_STATUS, idField = SysRole.Fields.roleId)
    public int updateRoleStatus(SysRole role) {
        SysRoleServiceImplFacility.checkAllowed(role.getRoleId());
        checkRoleDataScope(role.getRoleId());
        SysRole patch = new SysRole(role.getRoleId());
        patch.setStatus(role.getStatus());
        return roleMapper.updateRole(patch);
    }

    /**
     * 修改数据权限信息
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = SCOPE, idField = SysRole.Fields.roleId, relations = SysRole.Fields.deptIds)
    public int authDataScope(SysRole role) {
        SysRoleServiceImplFacility.checkAllowed(role.getRoleId());
        checkRoleDataScope(role.getRoleId());
        SysRole patch = new SysRole(role.getRoleId());
        patch.setDataScope(role.getDataScope());
        patch.setDeptCheckStrictly(role.isDeptCheckStrictly());
        SysRoleServiceImplFacility.requireUpdated(role, roleMapper.updateRole(patch));
        // 删除角色与部门关联
        roleDeptMapper.deleteRoleDeptByRoleId(role.getRoleId());
        // 新增角色和部门信息（数据权限）
        return insertRoleDept(role);
    }

    /**
     * 新增角色菜单信息
     *
     * @param role 角色对象
     */
    public int insertRoleMenu(SysRole role) {
        int rows = 1;
        // 新增用户与角色管理
        List<SysRoleMenu> list = new ArrayList<SysRoleMenu>();
        for (String menuId : role.getMenuIds()) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(role.getRoleId());
            rm.setMenuId(menuId);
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
        int rows = 1;
        // 新增角色与部门（数据权限）管理
        List<SysRoleDept> list = new ArrayList<SysRoleDept>();
        for (String deptId : role.getDeptIds()) {
            SysRoleDept rd = new SysRoleDept();
            rd.setRoleId(role.getRoleId());
            rd.setDeptId(deptId);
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
        return roleMapper.deleteRoleById(roleId);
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
        return roleMapper.deleteRoleByIds(roleIds);
    }

    /**
     * 取消授权用户角色
     *
     * @param userRole 用户和角色关联信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @ChangeAudit(source = ROLE, action = REVOKE, objectType = USER, idField = SysUserRole.Fields.userId,
            relations = SysUser.Fields.roleIds)
    public int deleteAuthUser(SysUserRole userRole) {
        return userRoleMapper.deleteUserRoleInfo(userRole);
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
        return userRoleMapper.deleteUserRoleInfos(roleId, userIds);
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
        checkRoleDataScope(roleId);
        // 新增用户与角色管理
        List<SysUserRole> list = new ArrayList<SysUserRole>();
        for (String userId : userIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            list.add(ur);
        }
        return userRoleMapper.batchUserRole(list);
    }

    private void checkRemovableRoles(String... roleIds) {
        SysRoleServiceImplFacility.checkAllowed(roleIds);
        checkRoleDataScope(roleIds);
        List<SysUserRole> assigned = new LambdaQueryChainWrapper<>(userRoleMapper).select(SysUserRole::getRoleId)
                .in(SysUserRole::getRoleId, Arrays.asList(roleIds)).groupBy(SysUserRole::getRoleId).list();
        if (!assigned.isEmpty()) {
            Set<String> used = assigned.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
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
