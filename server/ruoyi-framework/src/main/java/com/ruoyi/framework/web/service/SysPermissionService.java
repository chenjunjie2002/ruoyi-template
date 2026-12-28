package com.ruoyi.framework.web.service;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.framework.aspectj.DataScopeAspect;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户权限处理
 *
 * @author ruoyi
 */
@Component
public class SysPermissionService {
    /** 查询账号所属角色的服务。 */
    @Autowired
    private ISysRoleService roleService;

    /** 查询角色和账号菜单权限的服务。 */
    @Autowired
    private ISysMenuService menuService;

    /** 按可见范围查询变更记录的服务。 */
    @Autowired
    private ISysChangeLogService changeLogService;

    /** 重新加载最新用户状态及角色的服务。 */
    @Autowired
    private ISysUserService userService;

    /**
     * 重新加载有效账号的角色及菜单权限，更新会话授权信息。
     *
     * @param loginUser 待刷新的登录会话
     * @return 账号仍然有效且权限已刷新时为 true
     */
    public boolean refreshPermissions(LoginUser loginUser) {
        SysUser current = userService.selectUserById(loginUser.getUserId());
        if (current == null || !UserStatus.OK.getValue().equals(current.getStatus())) {
            return false;
        }
        loginUser.setUser(current);
        loginUser.setDeptId(current.getSysDeptId());
        loginUser.setPermissions(getMenuPermission(current));
        return true;
    }

    /**
     * 查询用户持有的角色标识，管理员使用专属角色标识。
     *
     * @param user 待授权的用户
     * @return 去重后的角色标识集合
     */
    public Set<String> getRolePermission(SysUser user) {
        Set<String> roles = new HashSet<String>();
        // 管理员拥有所有权限
        if (user.isAdmin()) {
            roles.add(Constants.SUPER_ADMIN);
        } else {
            roles.addAll(roleService.selectRolePermissionByUserId(user.getId()));
        }
        return roles;
    }

    /**
     * 汇总用户的菜单权限，管理员使用全局权限标识。
     *
     * @param user 待授权的用户
     * @return 去重后的菜单权限标识集合
     */
    public Set<String> getMenuPermission(SysUser user) {
        if (user.isAdmin()) {
            return new HashSet<String>(Set.of(Constants.ALL_PERMISSION));
        }
        // 只过滤登录身份。用户授权表单仍可显示已分配但停用的角色。
        List<SysRole> roles = user.getRoles() == null ? new ArrayList<SysRole>() : new ArrayList<SysRole>(user.getRoles());
        roles.removeIf((SysRole role) -> !EnableStatus.NORMAL.getValue().equals(role.getStatus()) || role.isAdmin());
        user.setRoles(roles);
        return menuService.selectRolePermissions(roles);
    }

    /**
     * 按当前用户可查看的用户、角色和部门范围分页查询变更记录。
     *
     * @param changeLogQueryDto 变更筛选及分页条件
     * @return 权限范围内的变更记录分页
     */
    public PageRes<SysChangeLogVo> accessibleChanges(SysChangeLogQueryDto changeLogQueryDto) {
        // 实时核验账号和权限后再启动分页，避免分页的是权限查询。
        LoginUser viewer = changeLogService.currentViewer();
        DataScopePojo userScope = DataScopeAspect.changeScope(viewer, ChangeLogConstants.USER_QUERY);
        DataScopePojo roleScope = DataScopeAspect.changeScope(viewer, ChangeLogConstants.ROLE_QUERY);
        DataScopePojo deptScope = DataScopeAspect.changeScope(viewer, ChangeLogConstants.DEPT_QUERY);
        return changeLogService.selectChanges(changeLogQueryDto, viewer, userScope, roleScope, deptScope);
    }
}
