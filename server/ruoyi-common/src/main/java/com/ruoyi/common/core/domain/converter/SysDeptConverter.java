package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.dto.SysDeptCreateDto;
import com.ruoyi.common.core.domain.dto.SysDeptEditDto;
import com.ruoyi.common.core.domain.dto.SysDeptListDto;
import com.ruoyi.common.core.domain.dto.SysUserDeptTreeDto;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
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

    public SysDeptQueryPojo sysDeptListDtoToSysDeptQueryPojo(SysDeptListDto source) {
        SysDeptQueryPojo result = new SysDeptQueryPojo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setStatus(source.getStatus());
        result.setFilterDeptId(source.getFilterDeptId());
        result.setFilterOrderNum(source.getFilterOrderNum());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterParentId(source.getFilterParentId());
        result.setFilterAncestors(source.getFilterAncestors());
        result.setFilterLeader(source.getFilterLeader());
        result.setFilterPhone(source.getFilterPhone());
        result.setFilterEmail(source.getFilterEmail());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        return result;
    }

    public SysDeptQueryPojo sysUserDeptTreeDtoToSysDeptQueryPojo(SysUserDeptTreeDto source) {
        SysDeptQueryPojo result = new SysDeptQueryPojo();
        result.setDeptId(source.getDeptId());
        result.setParentId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setStatus(source.getStatus());
        result.setFilterDeptId(source.getFilterDeptId());
        result.setFilterOrderNum(source.getFilterOrderNum());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterParentId(source.getFilterParentId());
        result.setFilterAncestors(source.getFilterAncestors());
        result.setFilterLeader(source.getFilterLeader());
        result.setFilterPhone(source.getFilterPhone());
        result.setFilterEmail(source.getFilterEmail());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        return result;
    }

    public SysDept sysDeptCreateDtoToSysDept(SysDeptCreateDto source) {
        SysDept result = new SysDept();
        result.setSysDeptId(source.getParentId());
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
        result.setId(source.getDeptId());
        result.setSysDeptId(source.getParentId());
        result.setDeptName(source.getDeptName());
        result.setOrderNum(source.getOrderNum());
        result.setLeader(source.getLeader());
        result.setPhone(source.getPhone());
        result.setEmail(source.getEmail());
        result.setStatus(source.getStatus());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDeptListVo sysDeptToSysDeptListVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysDeptListVo result = new SysDeptListVo();
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDeptDetailVo sysDeptToSysDeptDetailVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysDeptDetailVo result = new SysDeptDetailVo();
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setVersion(source.getVersion());
        return result;
    }

    public SysDeptParentVo sysDeptToSysDeptParentVo(SysDept source) {
        if (source == null) {
            return null;
        }
        SysDeptParentVo result = new SysDeptParentVo();
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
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
        result.setDeptId(source.getId());
        result.setParentId(source.getSysDeptId());
        result.setAncestors(source.getAncestors());
        result.setDeptName(source.getDeptName());
        result.setLeader(source.getLeader());
        result.setOrderNum(source.getOrderNum());
        result.setStatus(source.getStatus());
        return result;
    }
}
