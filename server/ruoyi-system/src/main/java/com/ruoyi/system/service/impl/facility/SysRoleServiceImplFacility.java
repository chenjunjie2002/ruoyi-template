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

/** 校验角色权限、唯一性、版本和删除限制。 */
@UtilityClass
public class SysRoleServiceImplFacility {
    /**
     * 检查请求中的全部角色编号是否在可见范围内。
     *
     * @param roleIds 待检查的角色编号集合
     * @param visible 应用数据范围后的角色查询结果
     * @throws ServiceException 至少一个编号不存在或不可见
     */
    public void checkDataScope(List<String> roleIds, List<SysRole> visible) {
        Set<String> allowed = visible.stream().map(SysRole::getId).collect(Collectors.toSet());
        if (!allowed.containsAll(roleIds)) {
            throw new ServiceException("没有权限访问角色数据！");
        }
    }

    /**
     * 校验角色编号非空，并禁止操作内置超级管理员角色。
     *
     * @param roleIds 本次操作的角色编号
     * @throws ServiceException 缺少编号或操作目标包含超级管理员
     */
    public void checkAllowed(String... roleIds) {
        if (ArrayUtil.isEmpty(roleIds) || Arrays.stream(roleIds).anyMatch(StrUtil::isBlank)) {
            throw new ServiceException(ErrorCodeEnums.INVALID_ARGUMENT);
        }
        if (ArrayUtil.contains(roleIds, UserConstants.ADMIN_ROLE_ID)) {
            throw new ServiceException("不允许操作超级管理员角色");
        }
    }

    /**
     * 检查角色名称是否已被其他记录使用，修改时排除自身。
     *
     * @param role 待保存的角色
     * @param existing 查询到的同名记录，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 角色名称已被占用
     */
    public void checkNameUnique(SysRole role, SysRole existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(role.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "角色'" + role.getRoleName() + "'失败，角色名称已存在");
        }
    }

    /**
     * 校验角色权限字符唯一，编辑时排除当前角色。
     *
     * @param role 待保存的角色
     * @param existing 具有相同权限字符的已有角色，未命中时为 null
     * @param create 是否为新增操作
     * @throws ServiceException 权限字符已被占用
     */
    public void checkKeyUnique(SysRole role, SysRole existing, boolean create) {
        if (existing != null && (create || !existing.getId().equals(role.getId()))) {
            String action = create ? "新增" : "修改";
            throw new ServiceException(action + "角色'" + role.getRoleName() + "'失败，角色权限已存在");
        }
    }

    /**
     * 校验角色按版本更新时是否命中记录。
     *
     * @param role 本次更新的角色
     * @param rows 数据库返回的受影响行数
     * @throws ServiceException 未命中记录，角色已删除或版本冲突
     */
    public void requireUpdated(SysRole role, int rows) {
        if (rows == 0) {
            throw new ServiceException(ErrorCodeEnums.VERSION_CONFLICT);
        }
    }

    /**
     * 阻止删除仍有用户关联的角色。
     *
     * @param assignedRole 已分配的角色名称或编号，没有关联时为 null
     * @throws ServiceException 角色仍在使用
     */
    public void checkRemovable(String assignedRole) {
        if (assignedRole != null) {
            throw new ServiceException(assignedRole + "已分配,不能删除");
        }
    }
}
