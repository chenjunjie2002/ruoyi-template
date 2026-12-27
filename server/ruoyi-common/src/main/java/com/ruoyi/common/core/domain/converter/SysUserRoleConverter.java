package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysRoleCancelUserDto;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import lombok.experimental.UtilityClass;

/** 将取消授权的请求转换为用户与角色的关联记录。 */
@UtilityClass
public class SysUserRoleConverter {

    /**
     * 提取取消单个角色授权需要的两个关联编号。
     *
     * @param source 取消用户授权请求
     * @return 待解除的用户与角色关联
     */
    public SysUserRole sysRoleCancelUserDtoToSysUserRole(SysRoleCancelUserDto source) {
        SysUserRole result = new SysUserRole();
        result.setSysRoleId(source.getRoleId());
        result.setSysUserId(source.getUserId());
        return result;
    }
}
