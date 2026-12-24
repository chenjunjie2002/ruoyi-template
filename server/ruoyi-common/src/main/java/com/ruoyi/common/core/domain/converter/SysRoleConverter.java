package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.dto.SysRoleCreateDto;
import com.ruoyi.common.core.domain.dto.SysRoleEditDto;
import com.ruoyi.common.core.domain.dto.SysRoleExportDto;
import com.ruoyi.common.core.domain.dto.SysRoleListDto;
import com.ruoyi.common.core.domain.dto.SysRoleScopeDto;
import com.ruoyi.common.core.domain.dto.SysRoleStatusDto;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
import com.ruoyi.common.core.domain.vo.SysRoleListVo;
import com.ruoyi.common.core.domain.vo.SysRoleOptionVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SysRoleConverter {

    public SysRole sysRoleListDtoToSysRole(SysRoleListDto source) {
        SysRole result = new SysRole();
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setStatus(source.getStatus());
        result.getParams().put(SysRoleListDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysRoleListDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysRoleListDto.Fields.filterRoleId, source.getFilterRoleId());
        result.getParams().put(SysRoleListDto.Fields.filterRoleSort, source.getFilterRoleSort());
        result.getParams().put(SysRoleListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysRoleListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysRoleListDto.Fields.filterDataScope, source.getFilterDataScope());
        result.getParams().put(SysRoleListDto.Fields.filterMenuCheckStrictly, source.getFilterMenuCheckStrictly());
        result.getParams().put(SysRoleListDto.Fields.filterDeptCheckStrictly, source.getFilterDeptCheckStrictly());
        result.getParams().put(SysRoleListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysRoleListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysRoleListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysRoleListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysRoleListDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysRole sysRoleExportDtoToSysRole(SysRoleExportDto source) {
        SysRole result = new SysRole();
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setStatus(source.getStatus());
        result.getParams().put(SysRoleExportDto.Fields.beginTime, source.getBeginTime());
        result.getParams().put(SysRoleExportDto.Fields.endTime, source.getEndTime());
        result.getParams().put(SysRoleExportDto.Fields.filterRoleId, source.getFilterRoleId());
        result.getParams().put(SysRoleExportDto.Fields.filterRoleSort, source.getFilterRoleSort());
        result.getParams().put(SysRoleExportDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysRoleExportDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysRoleExportDto.Fields.filterDataScope, source.getFilterDataScope());
        result.getParams().put(SysRoleExportDto.Fields.filterMenuCheckStrictly, source.getFilterMenuCheckStrictly());
        result.getParams().put(SysRoleExportDto.Fields.filterDeptCheckStrictly, source.getFilterDeptCheckStrictly());
        result.getParams().put(SysRoleExportDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysRoleExportDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysRoleExportDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysRoleExportDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysRoleExportDto.Fields.filterRemark, source.getFilterRemark());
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
        result.setRoleId(source.getRoleId());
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

    public SysRole sysRoleScopeDtoToSysRole(SysRoleScopeDto source) {
        SysRole result = new SysRole();
        result.setRoleId(source.getRoleId());
        result.setDataScope(source.getDataScope());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
        result.setDeptIds(source.getDeptIds());
        return result;
    }

    public SysRole sysRoleStatusDtoToSysRole(SysRoleStatusDto source) {
        SysRole result = new SysRole();
        result.setRoleId(source.getRoleId());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysRoleListVo sysRoleToSysRoleListVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysRoleListVo result = new SysRoleListVo();
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.isMenuCheckStrictly());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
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

    public SysRoleDetailVo sysRoleToSysRoleDetailVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysRoleDetailVo result = new SysRoleDetailVo();
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.isMenuCheckStrictly());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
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

    public SysRoleOptionVo sysRoleToSysRoleOptionVo(SysRole source) {
        if (source == null) {
            return null;
        }
        SysRoleOptionVo result = new SysRoleOptionVo();
        result.setRoleId(source.getRoleId());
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
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.isMenuCheckStrictly());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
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
        result.setRoleId(source.getRoleId());
        result.setRoleName(source.getRoleName());
        result.setRoleKey(source.getRoleKey());
        result.setRoleSort(source.getRoleSort());
        result.setDataScope(source.getDataScope());
        result.setMenuCheckStrictly(source.isMenuCheckStrictly());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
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
}
