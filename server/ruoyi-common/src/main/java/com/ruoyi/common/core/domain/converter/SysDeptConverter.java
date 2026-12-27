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

/** 映射部门表单、列表和各业务场景的部门选择树。 */
@UtilityClass
public class SysDeptConverter {

    /**
     * 提取部门列表请求中的筛选条件。
     *
     * @param source 部门列表请求
     * @return 供部门查询使用的条件对象
     */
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

    /**
     * 提取用户管理部门树的筛选条件。
     *
     * @param source 用户管理的部门树请求
     * @return 部门查询条件，数据范围由服务端补充
     */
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

    /**
     * 从新增表单提取部门的可写字段。
     *
     * @param source 部门新增请求
     * @return 待新增的部门实体
     */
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

    /**
     * 将部门编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 部门编辑请求
     * @return 带主键和版本号的部门实体
     */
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

    /**
     * 提取部门列表所需的展示字段。
     *
     * @param source 部门实体
     * @return 部门列表项，源对象为空时返回 null
     */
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

    /**
     * 将部门实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 部门实体
     * @return 部门详情，源对象为空时返回 null
     */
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

    /**
     * 将可作上级的部门转换为表单选项。
     *
     * @param source 部门实体
     * @return 上级部门候选项，源对象为空时返回 null
     */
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

    /**
     * 递归转换用户管理的部门选择树，保留禁用状态。
     *
     * @param source 部门树节点
     * @return 包含下级部门的选择项，叶节点的子列表为空
     */
    public SysUserDeptTreeVo treeSelectToSysUserDeptTreeVo(TreeSelect source) {
        SysUserDeptTreeVo result = new SysUserDeptTreeVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysDeptConverter::treeSelectToSysUserDeptTreeVo).toList());
        return result;
    }

    /**
     * 递归转换角色数据权限的部门树，保留禁用状态。
     *
     * @param source 部门树节点
     * @return 角色授权用的部门节点，叶节点的子列表为空
     */
    public SysRoleDeptTreeVo.DeptVo treeSelectToSysRoleDeptTreeVoDeptVo(TreeSelect source) {
        SysRoleDeptTreeVo.DeptVo result = new SysRoleDeptTreeVo.DeptVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysDeptConverter::treeSelectToSysRoleDeptTreeVoDeptVo).toList());
        return result;
    }

    /**
     * 提取用户列表中的所属部门。
     *
     * @param source 部门实体
     * @return 所属部门，源对象为空时返回 null
     */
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

    /**
     * 提取用户详情中的所属部门。
     *
     * @param source 部门实体
     * @return 所属部门，源对象为空时返回 null
     */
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

    /**
     * 提取用户角色授权页中的所属部门。
     *
     * @param source 部门实体
     * @return 所属部门，源对象为空时返回 null
     */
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

    /**
     * 提取个人资料中的所属部门。
     *
     * @param source 部门实体
     * @return 所属部门，源对象为空时返回 null
     */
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

    /**
     * 提取当前登录信息中的所属部门。
     *
     * @param source 部门实体
     * @return 所属部门，源对象为空时返回 null
     */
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
