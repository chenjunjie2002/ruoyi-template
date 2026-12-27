package com.ruoyi.common.core.domain.converter;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.dto.SysRegisterDto;
import com.ruoyi.common.core.domain.dto.SysRoleAllocatedUserListDto;
import com.ruoyi.common.core.domain.dto.SysRoleUnallocatedUserListDto;
import com.ruoyi.common.core.domain.dto.SysUserCreateDto;
import com.ruoyi.common.core.domain.dto.SysUserEditDto;
import com.ruoyi.common.core.domain.dto.SysUserExportDto;
import com.ruoyi.common.core.domain.dto.SysUserListDto;
import com.ruoyi.common.core.domain.dto.SysUserResetPwdDto;
import com.ruoyi.common.core.domain.dto.SysUserStatusDto;
import com.ruoyi.common.core.domain.dto.TestUserCreateDto;
import com.ruoyi.common.core.domain.dto.TestUserUpdateDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.pojo.SysUserExportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.domain.vo.SysLoginInfoVo;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.SysRoleAllocatedUserListVo;
import com.ruoyi.common.core.domain.vo.SysRoleUnallocatedUserListVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import com.ruoyi.common.core.domain.vo.SysUserListVo;
import com.ruoyi.common.core.domain.vo.TestUserDetailVo;
import com.ruoyi.common.core.domain.vo.TestUserListVo;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import lombok.experimental.UtilityClass;

import java.util.Map;

@UtilityClass
public class SysUserConverter {
    public SysUser updateUserProfileDtoToSysUser(UpdateUserProfileDto updateUserProfileDto) {
        SysUser user = new SysUser();
        user.setSysDeptId(UserConstants.KEEP_DEPT_ID);
        user.setVersion(updateUserProfileDto.getVersion());
        user.setNickName(updateUserProfileDto.getNickName());
        user.setPhonenumber(updateUserProfileDto.getPhonenumber());
        user.setEmail(updateUserProfileDto.getEmail());
        user.setSex(updateUserProfileDto.getSex());
        return user;
    }

    public SysUserQueryPojo sysUserListDtoToSysUserQueryPojo(SysUserListDto source) {
        SysUserQueryPojo result = new SysUserQueryPojo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.setFilterUserId(source.getFilterUserId());
        result.setFilterNickName(source.getFilterNickName());
        result.setFilterDeptId(source.getFilterDeptId());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterUserType(source.getFilterUserType());
        result.setFilterEmail(source.getFilterEmail());
        result.setFilterSex(source.getFilterSex());
        result.setFilterAvatar(source.getFilterAvatar());
        result.setFilterPasswordSet(source.getFilterPasswordSet());
        result.setFilterLoginIp(source.getFilterLoginIp());
        result.setBeginLoginDate(source.getBeginLoginDate());
        result.setEndLoginDate(source.getEndLoginDate());
        result.setBeginPwdUpdateDate(source.getBeginPwdUpdateDate());
        result.setEndPwdUpdateDate(source.getEndPwdUpdateDate());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        return result;
    }

    public SysUserQueryPojo sysUserExportDtoToSysUserQueryPojo(SysUserExportDto source) {
        SysUserQueryPojo result = new SysUserQueryPojo();
        result.setUserId(source.getUserId());
        result.setDeptId(source.getDeptId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.setFilterUserId(source.getFilterUserId());
        result.setFilterNickName(source.getFilterNickName());
        result.setFilterDeptId(source.getFilterDeptId());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterUserType(source.getFilterUserType());
        result.setFilterEmail(source.getFilterEmail());
        result.setFilterSex(source.getFilterSex());
        result.setFilterAvatar(source.getFilterAvatar());
        result.setFilterPasswordSet(source.getFilterPasswordSet());
        result.setFilterLoginIp(source.getFilterLoginIp());
        result.setBeginLoginDate(source.getBeginLoginDate());
        result.setEndLoginDate(source.getEndLoginDate());
        result.setBeginPwdUpdateDate(source.getBeginPwdUpdateDate());
        result.setEndPwdUpdateDate(source.getEndPwdUpdateDate());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        return result;
    }

    public SysUserQueryPojo sysRoleAllocatedUserListDtoToSysUserQueryPojo(SysRoleAllocatedUserListDto source) {
        SysUserQueryPojo result = new SysUserQueryPojo();
        result.setRoleId(source.getRoleId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.setFilterUserId(source.getFilterUserId());
        result.setFilterNickName(source.getFilterNickName());
        result.setFilterDeptId(source.getFilterDeptId());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterUserType(source.getFilterUserType());
        result.setFilterEmail(source.getFilterEmail());
        result.setFilterSex(source.getFilterSex());
        result.setFilterAvatar(source.getFilterAvatar());
        result.setFilterPasswordSet(source.getFilterPasswordSet());
        result.setFilterLoginIp(source.getFilterLoginIp());
        result.setBeginLoginDate(source.getBeginLoginDate());
        result.setEndLoginDate(source.getEndLoginDate());
        result.setBeginPwdUpdateDate(source.getBeginPwdUpdateDate());
        result.setEndPwdUpdateDate(source.getEndPwdUpdateDate());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        return result;
    }

    public SysUserQueryPojo sysRoleUnallocatedUserListDtoToSysUserQueryPojo(SysRoleUnallocatedUserListDto source) {
        SysUserQueryPojo result = new SysUserQueryPojo();
        result.setRoleId(source.getRoleId());
        result.setUserName(source.getUserName());
        result.setPhonenumber(source.getPhonenumber());
        result.setStatus(source.getStatus());
        result.setFilterUserId(source.getFilterUserId());
        result.setFilterNickName(source.getFilterNickName());
        result.setFilterDeptId(source.getFilterDeptId());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterUserType(source.getFilterUserType());
        result.setFilterEmail(source.getFilterEmail());
        result.setFilterSex(source.getFilterSex());
        result.setFilterAvatar(source.getFilterAvatar());
        result.setFilterPasswordSet(source.getFilterPasswordSet());
        result.setFilterLoginIp(source.getFilterLoginIp());
        result.setBeginLoginDate(source.getBeginLoginDate());
        result.setEndLoginDate(source.getEndLoginDate());
        result.setBeginPwdUpdateDate(source.getBeginPwdUpdateDate());
        result.setEndPwdUpdateDate(source.getEndPwdUpdateDate());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        return result;
    }

    public SysUser sysUserCreateDtoToSysUser(SysUserCreateDto source) {
        SysUser result = new SysUser();
        result.setSysDeptId(StrUtil.emptyToNull(StrUtil.trim(source.getDeptId())));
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
        result.setId(source.getUserId());
        result.setSysDeptId(StrUtil.emptyToNull(StrUtil.trim(source.getDeptId())));
        result.setUserName(source.getUserName());
        result.setNickName(source.getNickName());
        result.setEmail(source.getEmail());
        result.setPhonenumber(source.getPhonenumber());
        result.setSex(source.getSex());
        result.setStatus(source.getStatus());
        result.setRoleIds(source.getRoleIds());
        result.setPostIds(source.getPostIds());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysUser sysUserStatusDtoToSysUser(SysUserStatusDto source) {
        SysUser result = new SysUser();
        result.setId(source.getUserId());
        result.setStatus(source.getStatus());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysUser sysUserResetPwdDtoToSysUser(SysUserResetPwdDto source) {
        SysUser result = new SysUser();
        result.setId(source.getUserId());
        result.setPassword(SecurityUtils.encryptPassword(source.getPassword()));
        return result;
    }

    public SysRoleAllocatedUserListVo sysUserToSysRoleAllocatedUserListVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysRoleAllocatedUserListVo result = new SysRoleAllocatedUserListVo();
        result.setUserId(source.getId());
        result.setDeptId(source.getSysDeptId());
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
        result.setUserId(source.getId());
        result.setDeptId(source.getSysDeptId());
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
        result.setUserId(source.getId());
        result.setDeptId(source.getSysDeptId());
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
        result.setVersion(source.getVersion());
        return result;
    }

    public SysUserDetailVo.UserVo sysUserToSysUserDetailVoUserVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysUserDetailVo.UserVo result = new SysUserDetailVo.UserVo();
        result.setUserId(source.getId());
        result.setDeptId(source.getSysDeptId());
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
        result.setVersion(source.getVersion());
        return result;
    }

    public SysUserAuthRoleVo.UserVo sysUserToSysUserAuthRoleVoUserVo(SysUser source) {
        if (source == null) {
            return null;
        }
        SysUserAuthRoleVo.UserVo result = new SysUserAuthRoleVo.UserVo();
        result.setUserId(source.getId());
        result.setVersion(source.getVersion());
        result.setDeptId(source.getSysDeptId());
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
        result.setVersion(source.getVersion());
        result.setUserId(source.getId());
        result.setDeptId(source.getSysDeptId());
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
        result.setUserId(source.getId());
        result.setDeptId(source.getSysDeptId());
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
        user.setId(Convert.toStr(source.getUserId()));
        user.setUserName(source.getUsername());
        user.setPhonenumber(source.getMobile());
        return user;
    }

    public SysUser testUserUpdateDtoToSysUser(TestUserUpdateDto source) {
        SysUser user = new SysUser();
        user.setId(Convert.toStr(source.getUserId()));
        user.setUserName(source.getUsername());
        user.setPhonenumber(source.getMobile());
        return user;
    }

    public TestUserListVo sysUserToTestUserListVo(SysUser source) {
        return new TestUserListVo().setUserId(Convert.toInt(source.getId()))
                .setUsername(source.getUserName()).setMobile(source.getPhonenumber());
    }

    public TestUserDetailVo sysUserToTestUserDetailVo(SysUser source) {
        return new TestUserDetailVo().setUserId(Convert.toInt(source.getId()))
                .setUsername(source.getUserName()).setMobile(source.getPhonenumber());
    }

    public SysUserExportPojo sysUserToSysUserExportPojo(SysUser source) {
        SysUserExportPojo row = new SysUserExportPojo();
        row.setUserId(source.getId());
        row.setUserName(source.getUserName());
        row.setNickName(source.getNickName());
        row.setEmail(source.getEmail());
        row.setPhonenumber(source.getPhonenumber());
        row.setSex(ChangeLogConstants.label(SysUser.Fields.sex, source.getSex()));
        row.setStatus(ChangeLogConstants.label(SysUser.Fields.status, source.getStatus()));
        row.setLoginIp(source.getLoginIp());
        row.setLoginDate(source.getLoginDate());
        row.setDeptName(source.getDept() == null ? null : source.getDept().getDeptName());
        row.setLeader(source.getDept() == null ? null : source.getDept().getLeader());
        return row;
    }

    public SysUser sysUserImportPojoToSysUser(SysUserImportPojo row) {
        SysUser user = new SysUser();
        user.setSysDeptId(StrUtil.emptyToNull(StrUtil.trim(row.getDeptId())));
        user.setUserName(row.getUserName());
        user.setNickName(row.getNickName());
        user.setEmail(row.getEmail());
        user.setPhonenumber(row.getPhonenumber());
        user.setSex(importCode(SysUser.Fields.sex, row.getSex(), "用户性别"));
        user.setStatus(importCode(SysUser.Fields.status, row.getStatus(), "账号状态"));
        return user;
    }

    private String importCode(String field, String label, String column) {
        if (label == null || label.isBlank()) {
            return null;
        }
        Map<String, String> labels = ChangeLogConstants.VALUE_LABELS.get(field);
        for (Map.Entry<String, String> option : labels.entrySet()) {
            if (option.getValue().equals(label)) {
                return option.getKey();
            }
        }
        throw new ServiceException(column + "应填写" + String.join("、", labels.values()));
    }
}
