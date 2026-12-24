package com.ruoyi.common.core.domain.converter;

import cn.hutool.core.convert.Convert;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.dto.SysRegisterDto;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.dto.SysRoleAllocatedUserListDto;
import com.ruoyi.common.core.domain.dto.SysRoleUnallocatedUserListDto;
import com.ruoyi.common.core.domain.dto.SysUserCreateDto;
import com.ruoyi.common.core.domain.dto.SysUserEditDto;
import com.ruoyi.common.core.domain.dto.SysUserExportDto;
import com.ruoyi.common.core.domain.dto.SysUserListDto;
import com.ruoyi.common.core.domain.dto.SysUserResetPwdDto;
import com.ruoyi.common.core.domain.dto.SysUserStatusDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.vo.SysLoginInfoVo;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.SysRoleAllocatedUserListVo;
import com.ruoyi.common.core.domain.vo.SysRoleUnallocatedUserListVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import com.ruoyi.common.core.domain.vo.SysUserListVo;
import com.ruoyi.common.utils.SecurityUtils;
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

    public SysUser sysUserListDtoToSysUser(SysUserListDto source) {
        SysUser result = new SysUser();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.getParams().put(SysUserListDto.Fields.filterUserId, source.getFilterUserId());
        result.getParams().put(SysUserListDto.Fields.filterNickName, source.getFilterNickName());
        result.getParams().put(SysUserListDto.Fields.filterDeptId, source.getFilterDeptId());
        result.getParams().put(SysUserListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysUserListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysUserListDto.Fields.filterUserType, source.getFilterUserType());
        result.getParams().put(SysUserListDto.Fields.filterEmail, source.getFilterEmail());
        result.getParams().put(SysUserListDto.Fields.filterSex, source.getFilterSex());
        result.getParams().put(SysUserListDto.Fields.filterAvatar, source.getFilterAvatar());
        result.getParams().put(SysUserListDto.Fields.filterPasswordSet, source.getFilterPasswordSet());
        result.getParams().put(SysUserListDto.Fields.filterLoginIp, source.getFilterLoginIp());
        result.getParams().put(SysUserListDto.Fields.beginLoginDate, source.getBeginLoginDate());
        result.getParams().put(SysUserListDto.Fields.endLoginDate, source.getEndLoginDate());
        result.getParams().put(SysUserListDto.Fields.beginPwdUpdateDate, source.getBeginPwdUpdateDate());
        result.getParams().put(SysUserListDto.Fields.endPwdUpdateDate, source.getEndPwdUpdateDate());
        result.getParams().put(SysUserListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysUserListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysUserListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysUserListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysUserListDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysUserListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysUserListDto.Fields.endTime, source.getEndTime());
        return result;
    }

    public SysUser sysUserExportDtoToSysUser(SysUserExportDto source) {
        SysUser result = new SysUser();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.getParams().put(SysUserExportDto.Fields.filterUserId, source.getFilterUserId());
        result.getParams().put(SysUserExportDto.Fields.filterNickName, source.getFilterNickName());
        result.getParams().put(SysUserExportDto.Fields.filterDeptId, source.getFilterDeptId());
        result.getParams().put(SysUserExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysUserExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysUserExportDto.Fields.filterUserType, source.getFilterUserType());
        result.getParams().put(SysUserExportDto.Fields.filterEmail, source.getFilterEmail());
        result.getParams().put(SysUserExportDto.Fields.filterSex, source.getFilterSex());
        result.getParams().put(SysUserExportDto.Fields.filterAvatar, source.getFilterAvatar());
        result.getParams().put(SysUserExportDto.Fields.filterPasswordSet, source.getFilterPasswordSet());
        result.getParams().put(SysUserExportDto.Fields.filterLoginIp, source.getFilterLoginIp());
        result.getParams().put(SysUserExportDto.Fields.beginLoginDate, source.getBeginLoginDate());
        result.getParams().put(SysUserExportDto.Fields.endLoginDate, source.getEndLoginDate());
        result.getParams().put(SysUserExportDto.Fields.beginPwdUpdateDate, source.getBeginPwdUpdateDate());
        result.getParams().put(SysUserExportDto.Fields.endPwdUpdateDate, source.getEndPwdUpdateDate());
        result.getParams().put(SysUserExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysUserExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysUserExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysUserExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysUserExportDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysUserExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysUserExportDto.Fields.endTime, source.getEndTime());
        return result;
    }

    public SysUser sysRoleAllocatedUserListDtoToSysUser(SysRoleAllocatedUserListDto source) {
        SysUser result = new SysUser();
        result.setRoleId(source.getRoleId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterUserId, source.getFilterUserId());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterNickName, source.getFilterNickName());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterDeptId, source.getFilterDeptId());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterUserType, source.getFilterUserType());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterEmail, source.getFilterEmail());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterSex, source.getFilterSex());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterAvatar, source.getFilterAvatar());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterPasswordSet, source.getFilterPasswordSet());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterLoginIp, source.getFilterLoginIp());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.beginLoginDate, source.getBeginLoginDate());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.endLoginDate, source.getEndLoginDate());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.beginPwdUpdateDate, source.getBeginPwdUpdateDate());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.endPwdUpdateDate, source.getEndPwdUpdateDate());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysRoleAllocatedUserListDto.Fields.endTime, source.getEndTime());
        return result;
    }

    public SysUser sysRoleUnallocatedUserListDtoToSysUser(SysRoleUnallocatedUserListDto source) {
        SysUser result = new SysUser();
        result.setRoleId(source.getRoleId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterUserId, source.getFilterUserId());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterNickName, source.getFilterNickName());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterDeptId, source.getFilterDeptId());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterUserType, source.getFilterUserType());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterEmail, source.getFilterEmail());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterSex, source.getFilterSex());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterAvatar, source.getFilterAvatar());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterPasswordSet, source.getFilterPasswordSet());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterLoginIp, source.getFilterLoginIp());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.beginLoginDate, source.getBeginLoginDate());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.endLoginDate, source.getEndLoginDate());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.beginPwdUpdateDate, source.getBeginPwdUpdateDate());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.endPwdUpdateDate, source.getEndPwdUpdateDate());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.filterRemark, source.getFilterRemark());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysRoleUnallocatedUserListDto.Fields.endTime, source.getEndTime());
        return result;
    }

    public SysUser sysUserCreateDtoToSysUser(SysUserCreateDto source) {
        SysUser result = new SysUser();
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setStatus(source.getStatus());
        result.setRoleIds(source.getRoleIds());
        result.setPostIds(source.getPostIds());
        result.setRemark(source.getRemark());
        result.setPassword(SecurityUtils.encryptPassword(source.getPassword()));
        return result;
    }

    public SysUser sysUserEditDtoToSysUser(SysUserEditDto source) {
        SysUser result = new SysUser();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setStatus(source.getStatus());
        result.setRoleIds(source.getRoleIds());
        result.setPostIds(source.getPostIds());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysUser sysUserStatusDtoToSysUser(SysUserStatusDto source) {
        SysUser result = new SysUser();
        result.setUserId(source.getUserId());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysUser sysUserResetPwdDtoToSysUser(SysUserResetPwdDto source) {
        SysUser result = new SysUser();
        result.setUserId(source.getUserId());
        result.setPassword(SecurityUtils.encryptPassword(source.getPassword()));
        return result;
    }

    public SysRoleAllocatedUserListVo sysUserToSysRoleAllocatedUserListVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysRoleAllocatedUserListVo result = new SysRoleAllocatedUserListVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setCreateTime(source.getCreateTime());
        return result;
    }

    public SysRoleUnallocatedUserListVo sysUserToSysRoleUnallocatedUserListVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysRoleUnallocatedUserListVo result = new SysRoleUnallocatedUserListVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setCreateTime(source.getCreateTime());
        return result;
    }

    public SysUserListVo sysUserToSysUserListVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysUserListVo result = new SysUserListVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setUserType(source.getUserType());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setLoginIp(source.getLoginIp());
        result.setLoginDate(source.getLoginDate());
        result.setPwdUpdateDate(source.getPwdUpdateDate());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setDept(SysDeptConverter.sysDeptToSysUserListVoDeptVo(source.getDept()));
        return result;
    }

    public SysUserDetailVo.UserVo sysUserToSysUserDetailVoUserVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysUserDetailVo.UserVo result = new SysUserDetailVo.UserVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setUserType(source.getUserType());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setLoginIp(source.getLoginIp());
        result.setLoginDate(source.getLoginDate());
        result.setPwdUpdateDate(source.getPwdUpdateDate());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setDept(SysDeptConverter.sysDeptToSysUserDetailVoDeptVo(source.getDept()));
        return result;
    }

    public SysUserAuthRoleVo.UserVo sysUserToSysUserAuthRoleVoUserVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysUserAuthRoleVo.UserVo result = new SysUserAuthRoleVo.UserVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setUserType(source.getUserType());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setLoginIp(source.getLoginIp());
        result.setLoginDate(source.getLoginDate());
        result.setPwdUpdateDate(source.getPwdUpdateDate());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setDept(SysDeptConverter.sysDeptToSysUserAuthRoleVoDeptVo(source.getDept()));
        return result;
    }

    public SysProfileVo.UserVo sysUserToSysProfileVoUserVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysProfileVo.UserVo result = new SysProfileVo.UserVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setUserType(source.getUserType());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setLoginIp(source.getLoginIp());
        result.setLoginDate(source.getLoginDate());
        result.setPwdUpdateDate(source.getPwdUpdateDate());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setDept(SysDeptConverter.sysDeptToSysProfileVoDeptVo(source.getDept()));
        return result;
    }

    public SysLoginInfoVo.UserVo sysUserToSysLoginInfoVoUserVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysLoginInfoVo.UserVo result = new SysLoginInfoVo.UserVo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setUserType(source.getUserType());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setAvatar(source.getAvatar());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setLoginIp(source.getLoginIp());
        result.setLoginDate(source.getLoginDate());
        result.setPwdUpdateDate(source.getPwdUpdateDate());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setDept(SysDeptConverter.sysDeptToSysLoginInfoVoDeptVo(source.getDept()));
        return result;
    }

    public SysUser sysRegisterDtoToSysUser(SysRegisterDto source) {
        SysUser user = new SysUser();
        user.setUserName(source.getUsername());
        user.setNickName(source.getUsername());
        user.setPwdUpdateDate(DateUtils.getNowDate());
        user.setPassword(SecurityUtils.encryptPassword(source.getPassword()));
        return user;
    }

    public SysUser testUserCreateDtoToSysUser(TestUserCreateDto source) {
        SysUser user = new SysUser();
        user.setUserId(Convert.toStr(source.getUserId()));
        user.setUserName(source.getUsername());
        user.setPhonenumber(source.getMobile());
        return user;
    }

    public SysUser testUserUpdateDtoToSysUser(TestUserUpdateDto source) {
        SysUser user = new SysUser();
        user.setUserId(Convert.toStr(source.getUserId()));
        user.setUserName(source.getUsername());
        user.setPhonenumber(source.getMobile());
        return user;
    }

    public TestUserListVo sysUserToTestUserListVo(SysUser source) {
        return new TestUserListVo().setUserId(Convert.toInt(source.getUserId()))
                .setUsername(source.getUserName()).setMobile(source.getPhonenumber());
    }

    public TestUserDetailVo sysUserToTestUserDetailVo(SysUser source) {
        return new TestUserDetailVo().setUserId(Convert.toInt(source.getUserId()))
                .setUsername(source.getUserName()).setMobile(source.getPhonenumber());
    }
}
