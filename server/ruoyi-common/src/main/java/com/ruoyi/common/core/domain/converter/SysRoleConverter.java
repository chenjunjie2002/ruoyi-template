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

/** 映射角色表单、数据权限、用户授权选项和导出行。 */
@UtilityClass
public class SysRoleConverter {

    /**
     * 提取角色列表请求中的筛选条件。
     *
     * @param source 角色列表请求
     * @return 供角色查询使用的条件对象
     */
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

    /**
     * 提取角色导出请求中的筛选条件。
     *
     * @param source 角色导出请求
     * @return 供角色查询使用的条件对象
     */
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

    /**
     * 从新增表单提取角色的可写字段。
     *
     * @param source 角色新增请求
     * @return 待新增的角色实体
     */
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

    /**
     * 将角色编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 角色编辑请求
     * @return 带主键和版本号的角色实体
     */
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

    /**
     * 映射角色数据范围、部门树联动设置及所选部门。
     *
     * @param source 角色数据权限请求
     * @return 带角色编号和版本号的授权记录
     */
    public SysRole sysRoleScopeDtoToSysRole(SysRoleScopeDto source) {
        SysRole result = new SysRole();
        result.setId(source.getRoleId());
        result.setDataScope(source.getDataScope());
        result.setDeptCheckStrictly(source.isDeptCheckStrictly());
        result.setDeptIds(source.getDeptIds());
        result.setVersion(source.getVersion());
        return result;
    }

    /**
     * 提取角色启停操作需要的标识、版本和目标状态。
     *
     * @param source 角色状态变更请求
     * @return 用于更新状态的角色实体
     */
    public SysRole sysRoleStatusDtoToSysRole(SysRoleStatusDto source) {
        SysRole result = new SysRole();
        result.setId(source.getRoleId());
        result.setStatus(source.getStatus());
        result.setVersion(source.getVersion());
        return result;
    }

    /**
     * 提取角色列表所需的展示字段。
     *
     * @param source 角色实体
     * @return 角色列表项，源对象为空时返回 null
     */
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

    /**
     * 将角色实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 角色实体
     * @return 角色详情，源对象为空时返回 null
     */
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

    /**
     * 提取角色选择器需要的字段。
     *
     * @param source 角色实体
     * @return 角色选项，源对象为空时返回 null
     */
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

    /**
     * 提取用户详情中的角色选项。
     *
     * @param source 角色实体
     * @return 角色选项，源对象为空时返回 null
     */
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

    /**
     * 提取用户角色授权页中的带授权标记的角色选项。
     *
     * @param source 角色实体
     * @return 带授权标记的角色选项，源对象为空时返回 null
     */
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

    /**
     * 按 Excel 模板组装角色导出行。
     *
     * @param source 角色实体
     * @return 一行角色导出数据
     */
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
