package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysRoleCancelUserDto;
import com.ruoyi.common.core.domain.entity.SysUserRole;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysUserRoleConverter {

    public SysUserRole sysRoleCancelUserDtoToSysUserRole(SysRoleCancelUserDto source) {
        SysUserRole result = new SysUserRole();
        result.setRoleId(source.getRoleId());
        result.setUserId(source.getUserId());
        return result;
    }
}
