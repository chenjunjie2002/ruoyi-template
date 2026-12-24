package com.ruoyi.framework.web.service;

import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.framework.aspectj.DataScopeAspect;
import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.page.PageDomain;
import com.ruoyi.common.core.page.TableSupport;
import com.github.pagehelper.PageHelper;
import com.ruoyi.system.service.ISysChangeLogService;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysRoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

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
    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysMenuService menuService;

    @Autowired
    private ISysChangeLogService changeLogService;

    /**
     * 获取角色数据权限
     *
     * @param user 用户信息
     * @return 角色权限信息
     */
    public Set<String> getRolePermission(SysUser user) {
        Set<String> roles = new HashSet<String>();
        // 管理员拥有所有权限
        if (user.isAdmin()) {
            roles.add(Constants.SUPER_ADMIN);
        } else {
            roles.addAll(roleService.selectRolePermissionByUserId(user.getUserId()));
        }
        return roles;
    }

    /**
     * 获取菜单数据权限
     *
     * @param user 用户信息
     * @return 菜单权限信息
     */
    public Set<String> getMenuPermission(SysUser user) {
        Set<String> perms = new HashSet<String>();
        // 管理员拥有所有权限
        if (user.isAdmin()) {
            perms.add(Constants.ALL_PERMISSION);
        } else {
            List<SysRole> roles = user.getRoles();
            if (!CollectionUtils.isEmpty(roles)) {
                // 多角色设置permissions属性，以便数据权限匹配权限
                for (SysRole role : roles) {
                    if (StringUtils.equals(role.getStatus(), UserConstants.ROLE_NORMAL) && !role.isAdmin()) {
                        Set<String> rolePerms = menuService.selectMenuPermsByRoleId(role.getRoleId());
                        role.setPermissions(rolePerms);
                        perms.addAll(rolePerms);
                    }
                }
            } else {
                perms.addAll(menuService.selectMenuPermsByUserId(user.getUserId()));
            }
        }
        return perms;
    }

    public List<SysChangeLogVo> accessibleChanges(SysChangeLogQueryDto changeLogQueryDto) {
        // 实时核验账号和权限后再启动分页，避免分页的是权限查询。
        LoginUser viewer = changeLogService.currentViewer();
        String userScope = DataScopeAspect.changeScope(viewer, ChangeLogConstants.USER_QUERY, "u", "u");
        String roleScope = DataScopeAspect.changeScope(viewer, ChangeLogConstants.ROLE_QUERY, "", "r");
        String deptScope = DataScopeAspect.changeScope(viewer, ChangeLogConstants.DEPT_QUERY, "", "d");
        PageDomain page = TableSupport.buildPageRequest();
        try {
            PageHelper.startPage(Math.max(1, page.getPageNum()),
                    Math.min(ChangeLogConstants.MAX_PAGE_SIZE, Math.max(1, page.getPageSize())));
            return changeLogService.selectChanges(changeLogQueryDto, viewer, userScope, roleScope, deptScope);
        } finally {
            PageHelper.clearPage();
        }
    }
}
