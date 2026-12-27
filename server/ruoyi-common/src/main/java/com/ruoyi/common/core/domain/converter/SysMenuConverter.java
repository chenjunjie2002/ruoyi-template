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

/** 映射菜单编辑资料及菜单树和角色授权树的节点。 */
@UtilityClass
public class SysMenuConverter {

    /**
     * 提取菜单列表请求中的筛选条件。
     *
     * @param source 菜单列表请求
     * @return 供菜单查询使用的条件对象
     */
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

    /**
     * 提取菜单树的筛选条件。
     *
     * @param source 菜单选择树请求
     * @return 供查询菜单节点的条件对象
     */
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

    /**
     * 从新增表单提取菜单的可写字段。
     *
     * @param source 菜单新增请求
     * @return 待新增的菜单实体
     */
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

    /**
     * 将菜单编辑请求转换为更新记录，保留原版本号。
     *
     * @param source 菜单编辑请求
     * @return 带主键和版本号的菜单实体
     */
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

    /**
     * 提取菜单列表所需的展示字段。
     *
     * @param source 菜单实体
     * @return 菜单列表项，源对象为空时返回 null
     */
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

    /**
     * 将菜单实体转换为详情，保留编辑所需的版本号。
     *
     * @param source 菜单实体
     * @return 菜单详情，源对象为空时返回 null
     */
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

    /**
     * 递归转换菜单选择树，保留禁用状态。
     *
     * @param source 菜单树节点
     * @return 包含下级菜单的选择项，叶节点的子列表为空
     */
    public SysMenuTreeVo treeSelectToSysMenuTreeVo(TreeSelect source) {
        SysMenuTreeVo result = new SysMenuTreeVo();
        result.setId(source.getId());
        result.setLabel(source.getLabel());
        result.setDisabled(source.isDisabled());
        result.setChildren(source.getChildren() == null ? List.of() : source.getChildren().stream()
                .map(SysMenuConverter::treeSelectToSysMenuTreeVo).toList());
        return result;
    }

    /**
     * 递归转换角色授权用的菜单树。
     *
     * @param source 菜单树节点
     * @return 可供角色勾选的节点，叶节点的子列表为空
     */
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
