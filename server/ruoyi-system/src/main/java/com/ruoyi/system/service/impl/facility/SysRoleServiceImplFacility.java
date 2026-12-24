package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import lombok.experimental.UtilityClass;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@UtilityClass
public class SysRoleServiceImplFacility {
    public void checkDataScope(List<String> roleIds, List<SysRole> visible) {
        Set<String> allowed = visible.stream().map(SysRole::getRoleId).collect(Collectors.toSet());
        if (!allowed.containsAll(roleIds)) {
            throw new ServiceException("没有权限访问角色数据！");
        }
    }

    public void checkAllowed(String... roleIds) {
        if (ArrayUtil.isEmpty(roleIds) || Arrays.stream(roleIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        if (ArrayUtil.contains(roleIds, UserConstants.ADMIN_ROLE_ID)) {
            throw new ServiceException("不允许操作超级管理员角色");
        }
    }

    public void checkNameUnique(SysRole role, SysRole existing, boolean create) {
        if (existing != null && (create || !existing.getRoleId().equals(role.getRoleId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "角色'" + role.getRoleName() + "'失败，角色名称已存在");
        }
    }

    public void checkKeyUnique(SysRole role, SysRole existing, boolean create) {
        if (existing != null && (create || !existing.getRoleId().equals(role.getRoleId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "角色'" + role.getRoleName() + "'失败，角色权限已存在");
        }
    }

    public void requireUpdated(SysRole role, int rows) {
        if (rows == 0) {
            throw new ServiceException("修改角色'" + role.getRoleName() + "'失败，请联系管理员");
        }
    }

    public void checkRemovable(String assignedRole) {
        if (assignedRole != null) {
            throw new ServiceException(assignedRole + "已分配,不能删除");
        }
    }
}
