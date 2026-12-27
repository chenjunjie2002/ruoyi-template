package com.ruoyi.framework.aspectj;

import com.ruoyi.common.annotation.DataScope;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.DataScopePojo;
import com.ruoyi.common.core.domain.pojo.FileAccessPojo;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.security.context.PermissionContextHolder;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

/** 权限范围只由当前登录主体生成。SQL 与列名留在 Mapper，所有值使用预编译参数。 */
@Aspect
@Component
public class DataScopeAspect {
    @Before("@annotation(annotation)")
    public void applyScope(JoinPoint point, DataScope annotation) {
        String permission = StringUtils.defaultIfEmpty(annotation.permission(), PermissionContextHolder.getContext());
        DataScopePojo scope = visibility(SecurityUtils.getLoginUser().getUser(), permission);
        switch (point.getArgs()[0]) {
            case SysDeptQueryPojo query -> query.setScope(scope);
            case SysRoleQueryPojo query -> query.setScope(scope);
            case SysUserQueryPojo query -> query.setScope(scope);
            case FileAccessPojo access -> access.setScope(scope);
            default -> throw new IllegalStateException("数据权限查询缺少范围载体");
        }
    }

    public static DataScopePojo changeScope(LoginUser viewer, String permission) {
        if (!viewer.getUser().isAdmin() && !viewer.getPermissions().contains(permission)) {
            return new DataScopePojo();
        }
        return visibility(viewer.getUser(), permission);
    }

    static DataScopePojo visibility(SysUser user, String permission) {
        DataScopePojo scope = new DataScopePojo().setRoleIds(new ArrayList<String>());
        if (user.isAdmin()) {
            return scope.setUnrestricted(true);
        }
        for (SysRole role : user.getRoles()) {
            if (!UserConstants.ROLE_NORMAL.equals(role.getStatus())
                    || (StringUtils.isNotEmpty(permission)
                    && !StringUtils.containsAny(role.getPermissions(), Convert.toStrArray(permission)))) {
                continue;
            }
            String range = role.getDataScope();
            if (Constants.Dept.DATA_SCOPE_ALL.equals(range)) {
                return scope.setUnrestricted(true);
            }
            if (Constants.Dept.DATA_SCOPE_CUSTOM.equals(range)) {
                scope.getRoleIds().add(role.getId());
            } else if (Constants.Dept.DATA_SCOPE_DEPT.equals(range)) {
                scope.setDeptId(user.getSysDeptId());
            } else if (Constants.Dept.DATA_SCOPE_DEPT_AND_CHILD.equals(range)) {
                scope.setSubtreeId(user.getSysDeptId());
            } else if (Constants.Dept.DATA_SCOPE_SELF.equals(range)) {
                scope.setUserId(user.getId());
            }
        }
        return scope;
    }
}
