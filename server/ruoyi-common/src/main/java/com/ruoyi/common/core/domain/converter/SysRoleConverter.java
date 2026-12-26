package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.domain.dto.SysRoleCreateDto;
import com.ruoyi.common.core.domain.dto.SysRoleEditDto;
import com.ruoyi.common.core.domain.dto.SysRoleExportDto;
import com.ruoyi.common.core.domain.dto.SysRoleListDto;
import com.ruoyi.common.core.domain.dto.SysRoleScopeDto;
import com.ruoyi.common.core.domain.dto.SysRoleStatusDto;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.SysRoleExportPojo;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
import com.ruoyi.common.core.domain.vo.SysRoleListVo;
import com.ruoyi.common.core.domain.vo.SysRoleOptionVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysRoleConverter {

    public SysRoleQueryPojo sysRoleListDtoToSysRoleQueryPojo(SysRoleListDto source) {
        SysRoleQueryPojo result = new SysRoleQueryPojo();
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterRoleId(source.getFilterRoleId());
        result.setFilterRoleSort(source.getFilterRoleSort());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterDataScope(source.getFilterDataScope());
        result.setFilterMenuCheckStrictly(source.getFilterMenuCheckStrictly());
        result.setFilterDeptCheckStrictly(source.getFilterDeptCheckStrictly());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        return result;
    }

    public SysRoleQueryPojo sysRoleExportDtoToSysRoleQueryPojo(SysRoleExportDto source) {
        SysRoleQueryPojo result = new SysRoleQueryPojo();
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setStatus(source.getStatus());
        result.setBeginTime(source.getBeginTime());
        result.setEndTime(source.getEndTime());
        result.setFilterRoleId(source.getFilterRoleId());
        result.setFilterRoleSort(source.getFilterRoleSort());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterDataScope(source.getFilterDataScope());
        result.setFilterMenuCheckStrictly(source.getFilterMenuCheckStrictly());
        result.setFilterDeptCheckStrictly(source.getFilterDeptCheckStrictly());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        return result;
    }

    public SysRole sysRoleCreateDtoToSysRole(SysRoleCreateDto source) {
        SysRole result = new SysRole();
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.isMenuCheckStrictly());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
        result.setStatus(source.getStatus());
        result.setMenuIds(source.getMenuIds());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysRole sysRoleEditDtoToSysRole(SysRoleEditDto source) {
        SysRole result = new SysRole();
        result.setId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.isMenuCheckStrictly());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
        result.setStatus(source.getStatus());
        result.setMenuIds(source.getMenuIds());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysRole sysRoleScopeDtoToSysRole(SysRoleScopeDto source) {
        SysRole result = new SysRole();
        result.setId(source.getRoleId());
        result.setDataScope(source.getDataScope());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
        result.setDeptIds(source.getDeptIds());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysRole sysRoleStatusDtoToSysRole(SysRoleStatusDto source) {
        SysRole result = new SysRole();
        result.setId(source.getRoleId());
        result.setStatus(source.getStatus());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysRoleListVo sysRoleToSysRoleListVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysRoleListVo result = new SysRoleListVo();
        result.setRoleId(source.getId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.getMenuCheckStrictly());
        result.setDeptCheckStrictly(source.getDeptCheckStrictly());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setFlag(source.isFlag());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysRoleDetailVo sysRoleToSysRoleDetailVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysRoleDetailVo result = new SysRoleDetailVo();
        result.setRoleId(source.getId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.getMenuCheckStrictly());
        result.setDeptCheckStrictly(source.getDeptCheckStrictly());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setFlag(source.isFlag());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysRoleOptionVo sysRoleToSysRoleOptionVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysRoleOptionVo result = new SysRoleOptionVo();
        result.setRoleId(source.getId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        return result;
    }

    public SysUserDetailVo.RoleVo sysRoleToSysUserDetailVoRoleVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysUserDetailVo.RoleVo result = new SysUserDetailVo.RoleVo();
        result.setRoleId(source.getId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.getMenuCheckStrictly());
        result.setDeptCheckStrictly(source.getDeptCheckStrictly());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setFlag(source.isFlag());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysUserAuthRoleVo.RoleVo sysRoleToSysUserAuthRoleVoRoleVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysUserAuthRoleVo.RoleVo result = new SysUserAuthRoleVo.RoleVo();
        result.setRoleId(source.getId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.getMenuCheckStrictly());
        result.setDeptCheckStrictly(source.getDeptCheckStrictly());
        result.setStatus(source.getStatus());
        result.setAdmin(source.isAdmin());
        result.setFlag(source.isFlag());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysRoleExportPojo sysRoleToSysRoleExportPojo(SysRole source) {
        SysRoleExportPojo row = new SysRoleExportPojo();
        row.setRoleId(source.getId());
        row.setRoleName(source.getRoleName());
        row.setRoleKey(source.getRoleKey());
        row.setRoleSort(source.getRoleSort());
        row.setDataScope(ChangeLogConstants.label(SysRole.Fields.dataScope, source.getDataScope()));
        row.setStatus(ChangeLogConstants.label(SysRole.Fields.status, source.getStatus()));
        return row;
    }
}
