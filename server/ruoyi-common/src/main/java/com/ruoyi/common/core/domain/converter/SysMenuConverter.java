package com.ruoyi.common.core.domain.converter;

import com.ruoyi.common.core.domain.TreeSelect;
import com.ruoyi.common.core.domain.dto.SysMenuCreateDto;
import com.ruoyi.common.core.domain.dto.SysMenuEditDto;
import com.ruoyi.common.core.domain.dto.SysMenuListDto;
import com.ruoyi.common.core.domain.dto.SysMenuTreeDto;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.vo.SysMenuDetailVo;
import com.ruoyi.common.core.domain.vo.SysMenuListVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;
import lombok.experimental.UtilityClass;

import java.util.List;

@UtilityClass
public class SysMenuConverter {

    public SysMenu sysMenuListDtoToSysMenu(SysMenuListDto source) {
        SysMenu result = new SysMenu();
        result.setMenuName(source.getMenuName());
        result.setStatus(source.getStatus());
        result.setVisible(source.getVisible());
        result.getParams().put(SysMenuListDto.Fields.filterMenuId, source.getFilterMenuId());
        result.getParams().put(SysMenuListDto.Fields.filterMenuType, source.getFilterMenuType());
        result.getParams().put(SysMenuListDto.Fields.filterOrderNum, source.getFilterOrderNum());
        result.getParams().put(SysMenuListDto.Fields.filterPerms, source.getFilterPerms());
        result.getParams().put(SysMenuListDto.Fields.filterComponent, source.getFilterComponent());
        result.getParams().put(SysMenuListDto.Fields.filterParentId, source.getFilterParentId());
        result.getParams().put(SysMenuListDto.Fields.filterPath, source.getFilterPath());
        result.getParams().put(SysMenuListDto.Fields.filterQuery, source.getFilterQuery());
        result.getParams().put(SysMenuListDto.Fields.filterRouteName, source.getFilterRouteName());
        result.getParams().put(SysMenuListDto.Fields.filterIsFrame, source.getFilterIsFrame());
        result.getParams().put(SysMenuListDto.Fields.filterIsCache, source.getFilterIsCache());
        result.getParams().put(SysMenuListDto.Fields.filterIcon, source.getFilterIcon());
        result.getParams().put(SysMenuListDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysMenuListDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysMenuListDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysMenuListDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysMenuListDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysMenuListDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysMenuListDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysMenu sysMenuTreeDtoToSysMenu(SysMenuTreeDto source) {
        SysMenu result = new SysMenu();
        result.setMenuName(source.getMenuName());
        result.setStatus(source.getStatus());
        result.setVisible(source.getVisible());
        result.getParams().put(SysMenuTreeDto.Fields.filterMenuId, source.getFilterMenuId());
        result.getParams().put(SysMenuTreeDto.Fields.filterMenuType, source.getFilterMenuType());
        result.getParams().put(SysMenuTreeDto.Fields.filterOrderNum, source.getFilterOrderNum());
        result.getParams().put(SysMenuTreeDto.Fields.filterPerms, source.getFilterPerms());
        result.getParams().put(SysMenuTreeDto.Fields.filterComponent, source.getFilterComponent());
        result.getParams().put(SysMenuTreeDto.Fields.filterParentId, source.getFilterParentId());
        result.getParams().put(SysMenuTreeDto.Fields.filterPath, source.getFilterPath());
        result.getParams().put(SysMenuTreeDto.Fields.filterQuery, source.getFilterQuery());
        result.getParams().put(SysMenuTreeDto.Fields.filterRouteName, source.getFilterRouteName());
        result.getParams().put(SysMenuTreeDto.Fields.filterIsFrame, source.getFilterIsFrame());
        result.getParams().put(SysMenuTreeDto.Fields.filterIsCache, source.getFilterIsCache());
        result.getParams().put(SysMenuTreeDto.Fields.filterIcon, source.getFilterIcon());
        result.getParams().put(SysMenuTreeDto.Fields.filterCreateBy, source.getFilterCreateBy());
        result.getParams().put(SysMenuTreeDto.Fields.beginCreateTime, source.getBeginCreateTime());
        result.getParams().put(SysMenuTreeDto.Fields.endCreateTime, source.getEndCreateTime());
        result.getParams().put(SysMenuTreeDto.Fields.filterUpdateBy, source.getFilterUpdateBy());
        result.getParams().put(SysMenuTreeDto.Fields.beginUpdateTime, source.getBeginUpdateTime());
        result.getParams().put(SysMenuTreeDto.Fields.endUpdateTime, source.getEndUpdateTime());
        result.getParams().put(SysMenuTreeDto.Fields.filterRemark, source.getFilterRemark());
        return result;
    }

    public SysMenu sysMenuCreateDtoToSysMenu(SysMenuCreateDto source) {
        SysMenu result = new SysMenu();
        result.setMenuName(source.getMenuName());
        result.setParentId(source.getParentId());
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
        result.setMenuId(source.getMenuId());
        result.setMenuName(source.getMenuName());
        result.setParentId(source.getParentId());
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

    public SysMenuListVo sysMenuToSysMenuListVo(SysMenu source) {
        if (source == null) {
            return null;
        }
        SysMenuListVo result = new SysMenuListVo();
        result.setMenuId(source.getMenuId());
        result.setMenuName(source.getMenuName());
        result.setParentName(source.getParentName());
        result.setParentId(source.getParentId());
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
        return result;
    }

    public SysMenuDetailVo sysMenuToSysMenuDetailVo(SysMenu source) {
        if (source == null) {
            return null;
        }
        SysMenuDetailVo result = new SysMenuDetailVo();
        result.setMenuId(source.getMenuId());
        result.setMenuName(source.getMenuName());
        result.setParentName(source.getParentName());
        result.setParentId(source.getParentId());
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
