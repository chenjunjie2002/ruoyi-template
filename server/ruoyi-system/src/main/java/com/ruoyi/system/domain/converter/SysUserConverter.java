package com.ruoyi.system.domain.converter;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.domain.dto.UpdateUserProfileDto;

public class SysUserConverter
{
    public static SysUser updateUserProfileDtoToSysUser(UpdateUserProfileDto updateUserProfileDto)
    {
        SysUser user = new SysUser();
        user.setDeptId(UserConstants.KEEP_DEPT_ID);
        user.setNickName(updateUserProfileDto.getNickName());
        user.setPhonenumber(updateUserProfileDto.getPhonenumber());
        user.setEmail(updateUserProfileDto.getEmail());
        user.setSex(updateUserProfileDto.getSex());
        return user;
    }
}
