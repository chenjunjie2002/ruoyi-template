package com.ruoyi.system.service.impl.facility;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.dto.UpdatePasswordDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.enums.ErrorCodeEnums;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@UtilityClass
public class SysUserServiceImplFacility {
    public void checkDataScope(List<String> userIds, List<SysUser> visible) {
        Set<String> allowed = visible.stream().map(SysUser::getId).collect(Collectors.toSet());
        if (!allowed.containsAll(userIds)) {
            throw new ServiceException("没有权限访问用户数据！");
        }
    }

    public boolean unique(SysUser user, SysUser existing) {
        return existing == null || existing.getId().equals(user.getId());
    }

    public void checkUnique(SysUser user, boolean unique, boolean create, String field) {
        if (!unique) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "用户'" + user.getUserName() + "'失败，" + field + "已存在");
        }
    }

    public void checkAllowed(String... userIds) {
        if (ArrayUtil.isEmpty(userIds) || Arrays.stream(userIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        if (ArrayUtil.contains(userIds, UserConstants.ADMIN_USER_ID)) {
            throw new ServiceException("不允许操作超级管理员用户");
        }
    }

    public void checkRemovable(String userId, String... userIds) {
        if (ArrayUtil.contains(userIds, userId)) {
            throw new ServiceException("当前用户不能删除");
        }
        checkAllowed(userIds);
    }

    public void checkImportRows(List<SysUserImportPojo> rows) {
        if (CollUtil.isEmpty(rows)) {
            throw new ServiceException("导入用户数据不能为空！");
        }
    }

    public SysUser requireUser(SysUser user) {
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        return user;
    }

    /** 旧口令和新口令仅与存储的密码摘要比较。 */
    public void checkPassword(UpdatePasswordDto updatePasswordDto, String password) {
        if (!SecurityUtils.matchesPassword(updatePasswordDto.getOldPassword(), password)) {
            throw new ServiceException("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(updatePasswordDto.getNewPassword(), password)) {
            throw new ServiceException("新密码不能与旧密码相同");
        }
    }

    public void checkAvatar(String key, String userId) {
        if (!StrUtil.startWith(key, Constants.FILE_AVATAR_PREFIX + userId + "/")) {
            throw new ServiceException("头像地址不正确");
        }
    }

    public void checkImportUser(Validator validator, SysUser user, SysUser existing, boolean duplicate,
                                boolean admin, Set<String> allowedUsers, Set<String> allowedDepts) {
        Set<ConstraintViolation<SysUser>> errors = validator.validate(user);
        if (!errors.isEmpty()) {
            throw new ServiceException(errors.stream()
                    .map((ConstraintViolation<SysUser> error) -> error.getPropertyPath() + ": " + error.getMessage())
                    .collect(Collectors.joining(", ")));
        }
        if (duplicate) {
            throw new ServiceException("用户账号已存在");
        }
        if (existing != null) {
            checkAllowed(existing.getId());
            if (!admin && !allowedUsers.contains(existing.getId())) {
                throw new ServiceException("没有权限访问用户数据！");
            }
        }
        String deptId = user.getSysDeptId();
        if (!admin && deptId != null && !UserConstants.KEEP_DEPT_ID.equals(deptId) && !allowedDepts.contains(deptId)) {
            throw new ServiceException("没有权限访问部门数据！");
        }
    }

    public void requireImportResult(int rows, boolean insert) {
        if (rows != 1) {
            throw new ServiceException(insert ? "所属部门不存在或已删除" : ErrorCodeEnums.VERSION_CONFLICT.getLabel());
        }
    }
}
