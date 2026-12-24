package com.ruoyi.web.controller.business;

import cn.hutool.core.util.StrUtil;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysMenuConverter;
import com.ruoyi.common.core.domain.dto.SysMenuCreateDto;
import com.ruoyi.common.core.domain.dto.SysMenuEditDto;
import com.ruoyi.common.core.domain.dto.SysMenuListDto;
import com.ruoyi.common.core.domain.dto.SysMenuSortDto;
import com.ruoyi.common.core.domain.dto.SysMenuTreeDto;
import com.ruoyi.common.core.domain.entity.SysMenu;
import com.ruoyi.common.core.domain.vo.SysMenuDetailVo;
import com.ruoyi.common.core.domain.vo.SysMenuListVo;
import com.ruoyi.common.core.domain.vo.SysMenuTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleMenuTreeVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.ISysMenuService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜单信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController extends BaseController {
    @Autowired
    private ISysMenuService menuService;

    /**
     * 获取菜单列表
     */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @GetMapping("/list")
    public R<List<SysMenuListVo>> list(SysMenuListDto sysMenuListDto) {
        SysMenu menu = SysMenuConverter.sysMenuListDtoToSysMenu(sysMenuListDto);
        return R.ok(menuService.selectMenuList(menu, getUserId()).stream()
                .map(SysMenuConverter::sysMenuToSysMenuListVo).toList());
    }

    /**
     * 根据菜单编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:menu:query')")
    @GetMapping(value = "/{menuId}")
    public R<SysMenuDetailVo> getInfo(@PathVariable String menuId) {
        return R.ok(SysMenuConverter.sysMenuToSysMenuDetailVo(menuService.selectMenuById(menuId)));
    }

    /**
     * 获取菜单下拉树列表
     */
    @GetMapping("/treeselect")
    public R<List<SysMenuTreeVo>> treeselect(SysMenuTreeDto sysMenuTreeDto) {
        SysMenu menu = SysMenuConverter.sysMenuTreeDtoToSysMenu(sysMenuTreeDto);
        return R.ok(menuService.treeOptions(menu, getUserId()));
    }

    /**
     * 加载对应角色菜单列表树
     */
    @GetMapping(value = "/roleMenuTreeselect/{roleId}")
    public R<SysRoleMenuTreeVo> roleMenuTreeselect(@PathVariable String roleId) {
        return R.ok(menuService.roleTree(roleId, getUserId()));
    }

    /**
     * 新增菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @Log(title = "菜单管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysMenuCreateDto sysMenuCreateDto) {
        return toResult(menuService.insertMenu(SysMenuConverter.sysMenuCreateDtoToSysMenu(sysMenuCreateDto)));
    }

    /**
     * 修改菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "菜单管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysMenuEditDto sysMenuEditDto) {
        return toResult(menuService.updateMenu(SysMenuConverter.sysMenuEditDtoToSysMenu(sysMenuEditDto)));
    }

    /**
     * 保存菜单排序
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "保存菜单排序", businessType = BusinessType.UPDATE)
    @PutMapping("/updateSort")
    public R<Void> updateSort(@Valid @RequestBody SysMenuSortDto sysMenuSortDto) {
        menuService.updateMenuSort(StrUtil.splitToArray(sysMenuSortDto.getMenuIds(), ','),
                StrUtil.splitToArray(sysMenuSortDto.getOrderNums(), ','));
        return R.ok();
    }

    /**
     * 删除菜单
     */
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @Log(title = "菜单管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{menuId}")
    public R<Void> remove(@PathVariable String menuId) {
        return toResult(menuService.deleteMenuById(menuId));
    }
}
