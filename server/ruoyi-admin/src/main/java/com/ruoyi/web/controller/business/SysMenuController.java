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
 * 菜单管理
 * 维护目录、页面菜单、按钮权限和授权树。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/menu")
public class SysMenuController {
    @Autowired
    private ISysMenuService menuService;

    /**
     * 查询菜单列表
     * 按当前用户权限筛选，客户端可按 parentId 组装树。需要 system:menu:list 权限。
     *
     * @param sysMenuListDto 菜单筛选条件，无条件时发送空对象
     * @return 未分页的菜单列表
     */
    @PreAuthorize("@ss.hasPermi('system:menu:list')")
    @PostMapping("/list")
    public R<List<SysMenuListVo>> list(@Valid @RequestBody SysMenuListDto sysMenuListDto) {
        SysMenuQueryPojo menu = SysMenuConverter.sysMenuListDtoToSysMenuQueryPojo(sysMenuListDto);
        return R.ok(menuService.selectMenuList(menu, SecurityUtils.getUserId()).stream()
                .map(SysMenuConverter::sysMenuToSysMenuListVo).toList());
    }

    /**
     * 获取菜单详情
     * 读取单个目录、菜单或按钮的配置。需要 system:menu:query 权限。
     *
     * @param request 菜单编号
     * @return 菜单的路由、权限、显示配置及版本号，菜单不存在时返回业务错误
     */
    @PreAuthorize("@ss.hasPermi('system:menu:query')")
    @PostMapping("/detail")
    public R<SysMenuDetailVo> getInfo(@Valid @RequestBody SysMenuDetailDto request) {
        return R.detail(SysMenuConverter.sysMenuToSysMenuDetailVo(menuService.selectMenuById(request.getMenuId())));
    }

    /**
     * 查询菜单选择树
     * 按当前账号可见的菜单构建树形选项。需要登录。
     *
     * @param sysMenuTreeDto 菜单筛选条件，无条件时发送空对象
     * @return 带禁用标记的菜单树
     */
    @PostMapping("/treeselect")
    public R<List<SysMenuTreeVo>> treeselect(@Valid @RequestBody SysMenuTreeDto sysMenuTreeDto) {
        SysMenuQueryPojo menu = SysMenuConverter.sysMenuTreeDtoToSysMenuQueryPojo(sysMenuTreeDto);
        return R.ok(menuService.treeOptions(menu, SecurityUtils.getUserId()));
    }

    /**
     * 查询角色菜单授权树
     * 在可见菜单树中回显数据范围内角色已选的菜单。需要 system:role:query 权限。
     *
     * @param request 待配置的角色编号
     * @return 菜单树及已选菜单编号
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/roleMenuTreeselect")
    public R<SysRoleMenuTreeVo> roleMenuTreeselect(@Valid @RequestBody SysRoleMenuTreeDto request) {
        return R.ok(menuService.roleTree(request.getRoleId(), SecurityUtils.getUserId()));
    }

    /**
     * 新增菜单
     * 按节点类型校验路由与权限，外链地址须以 http:// 或 https:// 开头。需要 system:menu:add 权限。
     *
     * @param sysMenuCreateDto 上级编号、节点类型、路由及权限配置
     * @return 菜单创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:menu:add')")
    @Log(title = "菜单管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysMenuCreateDto sysMenuCreateDto) {
        return R.changed(menuService.insertMenu(SysMenuConverter.sysMenuCreateDtoToSysMenu(sysMenuCreateDto)));
    }

    /**
     * 修改菜单
     * 按版本更新节点，不能把自己或自己的下级设为上级。需要 system:menu:edit 权限。
     *
     * @param sysMenuEditDto 菜单编号、版本号和节点配置
     * @return 菜单修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:menu:edit')")
    @Log(title = "菜单管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysMenuEditDto sysMenuEditDto) {
        return R.changed(menuService.updateMenu(SysMenuConverter.sysMenuEditDtoToSysMenu(sysMenuEditDto)));
    }

    /**
     * 批量调整菜单顺序
     * 菜单编号、顺序和版本按数组下标对应，任一记录冲突时整批回滚。需要 system:menu:edit 权限。
     *
     * @param sysMenuSortDto 等长的菜单编号、显示顺序和版本号数组
     * @return 排序保存结果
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
     * 存在子节点或已分配给角色的菜单无法删除。需要 system:menu:remove 权限。
     *
     * @param request 待删除的菜单编号
     * @return 菜单删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:menu:remove')")
    @Log(title = "菜单管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysMenuRemoveDto request) {
        return R.changed(menuService.deleteMenuById(request.getMenuId()));
    }
}
