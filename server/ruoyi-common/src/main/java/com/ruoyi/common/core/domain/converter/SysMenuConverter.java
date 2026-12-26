package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.dto.SysMenuCreateDto;
import com.ruoyi.common.core.domain.dto.SysMenuEditDto;
import com.ruoyi.common.core.domain.dto.SysMenuListDto;
import com.ruoyi.common.core.domain.dto.SysMenuTreeDto;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.vo.SysMenuDetailVo;
import com.ruoyi.common.core.domain.vo.SysMenuListVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysMenuConverter {

    public SysMenuQueryPojo sysMenuListDtoToSysMenuQueryPojo(SysMenuListDto source) {
        SysMenuQueryPojo result = new SysMenuQueryPojo();
        result.setMenuName(source.getMenuName());
        result.setStatus(source.getStatus());
        result.setVisible(source.getVisible());
        result.setFilterMenuId(source.getFilterMenuId());
        result.setFilterMenuType(source.getFilterMenuType());
        result.setFilterOrderNum(source.getFilterOrderNum());
        result.setFilterPerms(source.getFilterPerms());
        result.setFilterComponent(source.getFilterComponent());
        result.setFilterParentId(source.getFilterParentId());
        result.setFilterPath(source.getFilterPath());
        result.setFilterQuery(source.getFilterQuery());
        result.setFilterRouteName(source.getFilterRouteName());
        result.setFilterIsFrame(source.getFilterIsFrame());
        result.setFilterIsCache(source.getFilterIsCache());
        result.setFilterIcon(source.getFilterIcon());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        return result;
    }

    public SysMenuQueryPojo sysMenuTreeDtoToSysMenuQueryPojo(SysMenuTreeDto source) {
        SysMenuQueryPojo result = new SysMenuQueryPojo();
        result.setMenuName(source.getMenuName());
        result.setStatus(source.getStatus());
        result.setVisible(source.getVisible());
        result.setFilterMenuId(source.getFilterMenuId());
        result.setFilterMenuType(source.getFilterMenuType());
        result.setFilterOrderNum(source.getFilterOrderNum());
        result.setFilterPerms(source.getFilterPerms());
        result.setFilterComponent(source.getFilterComponent());
        result.setFilterParentId(source.getFilterParentId());
        result.setFilterPath(source.getFilterPath());
        result.setFilterQuery(source.getFilterQuery());
        result.setFilterRouteName(source.getFilterRouteName());
        result.setFilterIsFrame(source.getFilterIsFrame());
        result.setFilterIsCache(source.getFilterIsCache());
        result.setFilterIcon(source.getFilterIcon());
        result.setFilterCreateBy(source.getFilterCreateBy());
        result.setBeginCreateTime(source.getBeginCreateTime());
        result.setEndCreateTime(source.getEndCreateTime());
        result.setFilterUpdateBy(source.getFilterUpdateBy());
        result.setBeginUpdateTime(source.getBeginUpdateTime());
        result.setEndUpdateTime(source.getEndUpdateTime());
        result.setFilterRemark(source.getFilterRemark());
        return result;
    }

    public SysMenu sysMenuCreateDtoToSysMenu(SysMenuCreateDto source) {
        SysMenu result = new SysMenu();
        result.setMenuName(source.getMenuName());
        result.setSysMenuId(source.getParentId());
        result.setOrderNum(source.getOrderNum());
        result.setPath(source.getPath());
        result.setComponent(source.getComponent());
        result.setQuery(source.getQuery());
        result.setRouteName(source.getRouteName());
        result.setIsFrame(source.getIsFrame());
        result.setIsCache(source.getIsCache());
        result.setMenuType(source.getMenuType());
        result.setVisible(source.getVisible());
        result.setStatus(source.getStatus());
        result.setPerms(source.getPerms());
        result.setIcon(source.getIcon());
        result.setRemark(source.getRemark());
        return result;
    }

    public SysMenu sysMenuEditDtoToSysMenu(SysMenuEditDto source) {
        SysMenu result = new SysMenu();
        result.setId(source.getMenuId());
        result.setMenuName(source.getMenuName());
        result.setSysMenuId(source.getParentId());
        result.setOrderNum(source.getOrderNum());
        result.setPath(source.getPath());
        result.setComponent(source.getComponent());
        result.setQuery(source.getQuery());
        result.setRouteName(source.getRouteName());
        result.setIsFrame(source.getIsFrame());
        result.setIsCache(source.getIsCache());
        result.setMenuType(source.getMenuType());
        result.setVisible(source.getVisible());
        result.setStatus(source.getStatus());
        result.setPerms(source.getPerms());
        result.setIcon(source.getIcon());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysMenuListVo sysMenuToSysMenuListVo(SysMenu source) {
        if (source == null) {
            return null;
        }
        SysMenuListVo result = new SysMenuListVo();
        result.setMenuId(source.getId());
        result.setMenuName(source.getMenuName());
        result.setParentName(source.getParentName());
        result.setParentId(source.getSysMenuId());
        result.setOrderNum(source.getOrderNum());
        result.setPath(source.getPath());
        result.setComponent(source.getComponent());
        result.setQuery(source.getQuery());
        result.setRouteName(source.getRouteName());
        result.setIsFrame(source.getIsFrame());
        result.setIsCache(source.getIsCache());
        result.setMenuType(source.getMenuType());
        result.setVisible(source.getVisible());
        result.setStatus(source.getStatus());
        result.setPerms(source.getPerms());
        result.setIcon(source.getIcon());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysMenuDetailVo sysMenuToSysMenuDetailVo(SysMenu source) {
        if (source == null) {
            return null;
        }
        SysMenuDetailVo result = new SysMenuDetailVo();
        result.setMenuId(source.getId());
        result.setMenuName(source.getMenuName());
        result.setParentName(source.getParentName());
        result.setParentId(source.getSysMenuId());
        result.setOrderNum(source.getOrderNum());
        result.setPath(source.getPath());
        result.setComponent(source.getComponent());
        result.setQuery(source.getQuery());
        result.setRouteName(source.getRouteName());
        result.setIsFrame(source.getIsFrame());
        result.setIsCache(source.getIsCache());
        result.setMenuType(source.getMenuType());
        result.setVisible(source.getVisible());
        result.setStatus(source.getStatus());
        result.setPerms(source.getPerms());
        result.setIcon(source.getIcon());
        result.setCreateBy(source.getCreateBy());
        result.setCreateTime(source.getCreateTime());
        result.setUpdateBy(source.getUpdateBy());
        result.setUpdateTime(source.getUpdateTime());
        result.setRemark(source.getRemark());
        result.setVersion(source.getVersion());
        return result;
    }

    public SysMenuTreeVo treeSelectToSysMenuTreeVo(TreeSelect source) {
        SysMenuTreeVo result = new SysMenuTreeVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysMenuConverter::treeSelectToSysMenuTreeVo).toList());
        return result;
    }

    public SysRoleMenuTreeVo.MenuVo treeSelectToSysRoleMenuTreeVoMenuVo(TreeSelect source) {
        SysRoleMenuTreeVo.MenuVo result = new SysRoleMenuTreeVo.MenuVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysMenuConverter::treeSelectToSysRoleMenuTreeVoMenuVo).toList());
        return result;
    }
}
