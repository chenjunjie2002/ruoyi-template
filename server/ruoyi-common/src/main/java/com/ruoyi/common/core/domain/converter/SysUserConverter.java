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

/** 转换账号管理、个人资料及演示接口数据，处理用户导入和导出字段。 */
@UtilityClass
public class SysUserConverter {
    /**
     * 映射个人资料并标记保留当前所属部门。
     *
     * @param updateUserProfileDto 个人资料修改请求
     * @return 待服务层绑定当前账号的资料变更
     */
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

    /**
     * 提取用户列表请求中的筛选条件。
     *
     * @param source 用户列表请求
     * @return 供用户查询使用的条件对象
     */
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

    /**
     * 提取用户导出请求中的筛选条件。
     *
     * @param source 用户导出请求
     * @return 供用户查询使用的条件对象
     */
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

    /**
     * 提取查询指定角色已授权用户的条件。
     *
     * @param source 已授权用户分页请求
     * @return 包含角色编号的用户筛选条件
     */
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

    /**
     * 提取查询尚未获得指定角色的用户条件。
     *
     * @param source 待授权用户分页请求
     * @return 包含角色编号的用户筛选条件
     */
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

    /**
     * 提取新用户资料、岗位和角色编号，并生成初始密码摘要。
     *
     * @param source 用户新增请求
     * @return 待新增的用户实体
     */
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

    /**
     * 提取用户可编辑字段、版本及角色和岗位编号，排除密码与头像。
     *
     * @param source 用户编辑请求
     * @return 待保存的用户和关联编号
     */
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

    /**
     * 提取账号启停操作使用的用户编号、版本和目标状态。
     *
     * @param source 账号状态变更请求
     * @return 用于更新状态的用户实体
     */
    public SysUser sysUserStatusDtoToSysUser(SysUserStatusDto source) {
        SysUser result = new SysUser();
        result.setId(source.getUserId());
        result.setStatus(source.getStatus());
        result.setVersion(source.getVersion());
        return result;
    }

    /**
     * 为管理员指定的新密码生成摘要。
     *
     * @param source 用户编号和新密码
     * @return 仅包含用户编号和密码摘要的重置记录
     */
    public SysUser sysUserResetPwdDtoToSysUser(SysUserResetPwdDto source) {
        SysUser result = new SysUser();
        result.setId(source.getUserId());
        result.setPassword(SecurityUtils.encryptPassword(source.getPassword()));
        return result;
    }

    /**
     * 提取已获指定角色的用户资料。
     *
     * @param source 用户实体
     * @return 角色已授权用户列表项，源对象为空时返回 null
     */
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

    /**
     * 提取尚未获得指定角色的用户资料。
     *
     * @param source 用户实体
     * @return 角色待授权用户列表项，源对象为空时返回 null
     */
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

    /**
     * 提取用户列表所需的展示字段。
     *
     * @param source 用户实体
     * @return 用户列表项，源对象为空时返回 null
     */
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

    /**
     * 提取用户详情中的用户资料。
     *
     * @param source 用户实体
     * @return 用户资料，不含用户密码，源对象为空时返回 null
     */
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

    /**
     * 提取用户角色授权页中的用户资料。
     *
     * @param source 用户实体
     * @return 用户资料，不含用户密码，源对象为空时返回 null
     */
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

    /**
     * 提取个人资料中的用户资料。
     *
     * @param source 用户实体
     * @return 用户资料，不含用户密码，源对象为空时返回 null
     */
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

    /**
     * 提取当前登录信息中的用户资料。
     *
     * @param source 用户实体
     * @return 用户资料，不含用户密码，源对象为空时返回 null
     */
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

    /**
     * 以登录名初始化昵称，生成密码摘要并记录密码更新时间。
     *
     * @param source 注册请求
     * @return 待注册的用户
     */
    public SysUser sysRegisterDtoToSysUser(SysRegisterDto source) {
        SysUser user = new SysUser();
        user.setUserName(source.getUsername());
        user.setNickName(source.getUsername());
        user.setPwdUpdateDate(DateUtils.getNowDate());
        user.setPassword(SecurityUtils.encryptPassword(source.getPassword()));
        return user;
    }

    /**
     * 将演示用户的整数编号转换为字符串并填充账号和手机号。
     *
     * @param source 演示用户新增请求
     * @return 待保存的内存记录
     */
    public SysUser testUserCreateDtoToSysUser(TestUserCreateDto source) {
        SysUser user = new SysUser();
        user.setId(Convert.toStr(source.getUserId()));
        user.setUserName(source.getUsername());
        user.setPhonenumber(source.getMobile());
        return user;
    }

    /**
     * 将演示用户编辑请求映射为整条替换记录。
     *
     * @param source 演示用户修改请求
     * @return 待替换的内存记录
     */
    public SysUser testUserUpdateDtoToSysUser(TestUserUpdateDto source) {
        SysUser user = new SysUser();
        user.setId(Convert.toStr(source.getUserId()));
        user.setUserName(source.getUsername());
        user.setPhonenumber(source.getMobile());
        return user;
    }

    /**
     * 按演示接口的整数编号格式组装用户列表项。
     *
     * @param source 内存中的演示用户
     * @return 演示用户编号、账号和手机号
     */
    public TestUserListVo sysUserToTestUserListVo(SysUser source) {
        return new TestUserListVo().setUserId(Convert.toInt(source.getId()))
                .setUsername(source.getUserName()).setMobile(source.getPhonenumber());
    }

    /**
     * 按演示接口的整数编号格式组装用户详情。
     *
     * @param source 内存中的演示用户
     * @return 演示用户详情
     */
    public TestUserDetailVo sysUserToTestUserDetailVo(SysUser source) {
        return new TestUserDetailVo().setUserId(Convert.toInt(source.getId()))
                .setUsername(source.getUserName()).setMobile(source.getPhonenumber());
    }

    /**
     * 将性别和账号状态转换为显示名称，并附上部门名称与负责人。
     *
     * @param source 带部门资料的用户
     * @return Excel 用户导出行
     */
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

    /**
     * 整理部门编号并将导入行中的性别和状态名称还原为编码。
     *
     * @param row 模板中的一行用户数据
     * @return 待校验的用户实体
     * @throws ServiceException 性别或状态名称不在可选范围内
     */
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

    /**
     * 按导入模板中的显示名称反查业务编码。
     *
     * @param field 用于定位候选值的字段名
     * @param label 单元格文本
     * @param column 用于提示错误的中文列名
     * @return 匹配的编码，空白单元格返回 null
     * @throws ServiceException 单元格文本与所有选项均不匹配
     */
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
