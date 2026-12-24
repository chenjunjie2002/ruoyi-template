package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.dto.SysDeptCreateDto;
import com.ruoyi.common.core.domain.dto.SysDeptEditDto;
import com.ruoyi.common.core.domain.dto.SysDeptListDto;
import com.ruoyi.common.core.domain.dto.SysUserDeptTreeDto;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.vo.SysDeptDetailVo;
import com.ruoyi.common.core.domain.vo.SysDeptListVo;
import com.ruoyi.common.core.domain.vo.SysDeptParentVo;
import com.ruoyi.common.core.domain.vo.SysLoginInfoVo;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.SysRoleDeptTreeVo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDeptTreeVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import com.ruoyi.common.core.domain.vo.SysUserListVo;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysDeptConverter {

    public SysDept sysDeptListDtoToSysDept(SysDeptListDto source) {
        SysDept result = new SysDept();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setStatus(source.getStatus());
        result.getParams().put(SysDeptListDto.Fields.filterDeptId, source.getFilterDeptId());
        result.getParams().put(SysDeptListDto.Fields.filterOrderNum, source.getFilterOrderNum());
        result.getParams().put(SysDeptListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysDeptListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysDeptListDto.Fields.filterParentId, source.getFilterParentId());
        result.getParams().put(SysDeptListDto.Fields.filterAncestors, source.getFilterAncestors());
        result.getParams().put(SysDeptListDto.Fields.filterLeader, source.getFilterLeader());
        result.getParams().put(SysDeptListDto.Fields.filterPhone, source.getFilterPhone());
        result.getParams().put(SysDeptListDto.Fields.filterEmail, source.getFilterEmail());
        result.getParams().put(SysDeptListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysDeptListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysDeptListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysDeptListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysDept sysUserDeptTreeDtoToSysDept(SysUserDeptTreeDto source) {
        SysDept result = new SysDept();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setStatus(source.getStatus());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterDeptId, source.getFilterDeptId());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterOrderNum, source.getFilterOrderNum());
        result.getParams().put(SysUserDeptTreeDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysUserDeptTreeDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterParentId, source.getFilterParentId());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterAncestors, source.getFilterAncestors());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterLeader, source.getFilterLeader());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterPhone, source.getFilterPhone());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterEmail, source.getFilterEmail());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysUserDeptTreeDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysUserDeptTreeDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysUserDeptTreeDto.Fields.endUpdateTime, source.getEndUpdateTime());
        return result;
    }

    public SysDept sysDeptCreateDtoToSysDept(SysDeptCreateDto source) {
        SysDept result = new SysDept();
        result.setParentId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setOrderNum(source.getOrderNum());
        result.setLeader(source.getLeader());
        result.setPhone(source.getPhone());
        result.setEmail(source.getEmail());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysDept sysDeptEditDtoToSysDept(SysDeptEditDto source) {
        SysDept result = new SysDept();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setOrderNum(source.getOrderNum());
        result.setLeader(source.getLeader());
        result.setPhone(source.getPhone());
        result.setEmail(source.getEmail());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysDeptListVo sysDeptToSysDeptListVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysDeptListVo result = new SysDeptListVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setOrderNum(source.getOrderNum());
        result.setLeader(source.getLeader());
        result.setPhone(source.getPhone());
        result.setEmail(source.getEmail());
        result.setStatus(source.getStatus());
        result.setParentName(source.getParentName());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        return result;
    }

    public SysDeptDetailVo sysDeptToSysDeptDetailVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysDeptDetailVo result = new SysDeptDetailVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setOrderNum(source.getOrderNum());
        result.setLeader(source.getLeader());
        result.setPhone(source.getPhone());
        result.setEmail(source.getEmail());
        result.setStatus(source.getStatus());
        result.setParentName(source.getParentName());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        return result;
    }

    public SysDeptParentVo sysDeptToSysDeptParentVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysDeptParentVo result = new SysDeptParentVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setOrderNum(source.getOrderNum());
        result.setLeader(source.getLeader());
        result.setPhone(source.getPhone());
        result.setEmail(source.getEmail());
        result.setStatus(source.getStatus());
        result.setParentName(source.getParentName());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        return result;
    }

    public SysUserDeptTreeVo treeSelectToSysUserDeptTreeVo(TreeSelect source) {
        SysUserDeptTreeVo result = new SysUserDeptTreeVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysDeptConverter::treeSelectToSysUserDeptTreeVo).toList());
        return result;
    }

    public SysRoleDeptTreeVo.DeptVo treeSelectToSysRoleDeptTreeVoDeptVo(TreeSelect source) {
        SysRoleDeptTreeVo.DeptVo result = new SysRoleDeptTreeVo.DeptVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysDeptConverter::treeSelectToSysRoleDeptTreeVoDeptVo).toList());
        return result;
    }

    public SysUserListVo.DeptVo sysDeptToSysUserListVoDeptVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysUserListVo.DeptVo result = new SysUserListVo.DeptVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setLeader(source.getLeader());
        result.setOrderNum(source.getOrderNum());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysUserDetailVo.DeptVo sysDeptToSysUserDetailVoDeptVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysUserDetailVo.DeptVo result = new SysUserDetailVo.DeptVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setLeader(source.getLeader());
        result.setOrderNum(source.getOrderNum());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysUserAuthRoleVo.DeptVo sysDeptToSysUserAuthRoleVoDeptVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysUserAuthRoleVo.DeptVo result = new SysUserAuthRoleVo.DeptVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setLeader(source.getLeader());
        result.setOrderNum(source.getOrderNum());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysProfileVo.DeptVo sysDeptToSysProfileVoDeptVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysProfileVo.DeptVo result = new SysProfileVo.DeptVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setLeader(source.getLeader());
        result.setOrderNum(source.getOrderNum());
        result.setStatus(source.getStatus());
        return result;
    }

    public SysLoginInfoVo.DeptVo sysDeptToSysLoginInfoVoDeptVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysLoginInfoVo.DeptVo result = new SysLoginInfoVo.DeptVo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setLeader(source.getLeader());
        result.setOrderNum(source.getOrderNum());
        result.setStatus(source.getStatus());
        return result;
    }
}
