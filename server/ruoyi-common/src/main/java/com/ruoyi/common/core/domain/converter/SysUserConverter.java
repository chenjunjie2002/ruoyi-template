package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysUserConverter {
    public SysUser updateUserProfileDtoToSysUser(UpdateUserProfileDto updateUserProfileDto) {
        SysUser user = new SysUser();
        user.setDeptId(UserConstants.KEEP_DEPT_ID);
        user.setNickName(updateUserProfileDto.getNickName());
        user.setPhonenumber(updateUserProfileDto.getPhonenumber());
        user.setEmail(updateUserProfileDto.getEmail());
        user.setSex(updateUserProfileDto.getSex());
        return user;
    }
}
