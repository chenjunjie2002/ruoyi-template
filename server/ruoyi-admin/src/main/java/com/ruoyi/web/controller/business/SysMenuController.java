package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysMenuConverter;
import com.ruoyi.common.core.domain.dto.SysMenuCreateDto;
import com.ruoyi.common.core.domain.dto.SysMenuDetailDto;
import com.ruoyi.common.core.domain.dto.SysMenuEditDto;
import com.ruoyi.common.core.domain.dto.SysMenuListDto;
import com.ruoyi.common.core.domain.dto.SysMenuRemoveDto;
import com.ruoyi.common.core.domain.dto.SysMenuSortDto;
import com.ruoyi.common.core.domain.dto.SysMenuTreeDto;
import com.ruoyi.common.core.domain.dto.SysRoleMenuTreeDto;
import com.ruoyi.common.core.domain.pojo.SysMenuQueryPojo;
import com.ruoyi.common.core.domain.vo.SysMenuDetailVo;
import com.ruoyi.common.core.domain.vo.SysMenuListVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.ISysMenuService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜单信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController {
    @Autowired
    private ISysMenuService menuService;

    /**
     * 获取菜单列表
     */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @PostMapping("/list")
    public R<List<SysMenuListVo>> list(@Valid @RequestBody SysMenuListDto sysMenuListDto) {
        SysMenuQueryPojo menu = SysMenuConverter.sysMenuListDtoToSysMenuQueryPojo(sysMenuListDto);
        return R.ok(menuService.selectMenuList(menu, SecurityUtils.getUserId()).stream()
                .map(SysMenuConverter::sysMenuToSysMenuListVo).toList());
    }

    /**
     * 根据菜单编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:menu:query')")
    @PostMapping("/detail")
    public R<SysMenuDetailVo> getInfo(@Valid @RequestBody SysMenuDetailDto request) {
        return R.detail(SysMenuConverter.sysMenuToSysMenuDetailVo(menuService.selectMenuById(request.getMenuId())));
    }

    /**
     * 获取菜单下拉树列表
     */
    @PostMapping("/treeselect")
    public R<List<SysMenuTreeVo>> treeselect(@Valid @RequestBody SysMenuTreeDto sysMenuTreeDto) {
        SysMenuQueryPojo menu = SysMenuConverter.sysMenuTreeDtoToSysMenuQueryPojo(sysMenuTreeDto);
        return R.ok(menuService.treeOptions(menu, SecurityUtils.getUserId()));
    }

    /**
     * 加载对应角色菜单列表树
     */
    @PostMapping("/roleMenuTreeselect")
    public R<SysRoleMenuTreeVo> roleMenuTreeselect(@Valid @RequestBody SysRoleMenuTreeDto request) {
        return R.ok(menuService.roleTree(request.getRoleId(), SecurityUtils.getUserId()));
    }

    /**
     * 新增菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @Log(title = "菜单管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysMenuCreateDto sysMenuCreateDto) {
        return R.changed(menuService.insertMenu(SysMenuConverter.sysMenuCreateDtoToSysMenu(sysMenuCreateDto)));
    }

    /**
     * 修改菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "菜单管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysMenuEditDto sysMenuEditDto) {
        return R.changed(menuService.updateMenu(SysMenuConverter.sysMenuEditDtoToSysMenu(sysMenuEditDto)));
    }

    /**
     * 保存菜单排序
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "保存菜单排序", businessType = BusinessType.UPDATE)
    @PostMapping("/updateSort")
    public R<Void> updateSort(@Valid @RequestBody SysMenuSortDto sysMenuSortDto) {
        menuService.updateMenuSort(sysMenuSortDto.getMenuIds(), sysMenuSortDto.getOrderNums(), sysMenuSortDto.getVersions());
        return R.ok();
    }

    /**
     * 删除菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @Log(title = "菜单管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysMenuRemoveDto request) {
        return R.changed(menuService.deleteMenuById(request.getMenuId()));
    }
}
