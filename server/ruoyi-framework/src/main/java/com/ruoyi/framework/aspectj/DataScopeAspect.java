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
    /**
     * 从登录身份和当前权限生成数据范围，写入查询的首个参数。
     *
     * @param point 待执行的查询调用
     * @param annotation 声明权限标识的数据范围规则
     */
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

    /**
     * 为变更日志中的对象查询计算可见范围。
     *
     * @param viewer 查看变更的登录主体
     * @param permission 目标对象所需的查询权限
     * @return 可见数据范围，缺少权限时返回空范围
     */
    public static DataScopePojo changeScope(LoginUser viewer, String permission) {
        if (!viewer.getUser().isAdmin() && !viewer.getPermissions().contains(permission)) {
            return new DataScopePojo();
        }
        return visibility(viewer.getUser(), permission);
    }

    /**
     * 合并正常且符合权限要求的角色所允许的数据范围。
     *
     * @param user 含角色及部门的用户
     * @param permission 用于筛选角色的权限标识
     * @return 全部、自定义部门、部门树或本人等可见范围
     */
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
