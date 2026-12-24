package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysRoleConverter;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.converter.SysUserRoleConverter;
import com.ruoyi.common.core.domain.dto.SysRoleAllocatedUserListDto;
import com.ruoyi.common.core.domain.dto.SysRoleCancelUserDto;
import com.ruoyi.common.core.domain.dto.SysRoleCancelUsersDto;
import com.ruoyi.common.core.domain.dto.SysRoleCreateDto;
import com.ruoyi.common.core.domain.dto.SysRoleEditDto;
import com.ruoyi.common.core.domain.dto.SysRoleExportDto;
import com.ruoyi.common.core.domain.dto.SysRoleListDto;
import com.ruoyi.common.core.domain.dto.SysRoleScopeDto;
import com.ruoyi.common.core.domain.dto.SysRoleSelectUsersDto;
import com.ruoyi.common.core.domain.dto.SysRoleStatusDto;
import com.ruoyi.common.core.domain.dto.SysRoleUnallocatedUserListDto;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.vo.SysRoleAllocatedUserListVo;
import com.ruoyi.common.core.domain.vo.SysRoleDeptTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
import com.ruoyi.common.core.domain.vo.SysRoleListVo;
import com.ruoyi.common.core.domain.vo.SysRoleOptionVo;
import com.ruoyi.common.core.domain.vo.SysRoleUnallocatedUserListVo;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/role")
public class SysRoleController extends BaseController {
    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysDeptService deptService;

    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @GetMapping("/list")
    public TableDataInfo<SysRoleListVo> list(SysRoleListDto sysRoleListDto) {
        SysRole role = SysRoleConverter.sysRoleListDtoToSysRole(sysRoleListDto);
        startPage();
        return getDataTable(roleService.selectRoleList(role), SysRoleConverter::sysRoleToSysRoleListVo);
    }

    @Log(title = "角色管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:role:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, SysRoleExportDto sysRoleExportDto) {
        SysRole role = SysRoleConverter.sysRoleExportDtoToSysRole(sysRoleExportDto);
        List<SysRole> list = roleService.selectRoleList(role);
        ExcelUtil<SysRole> util = new ExcelUtil<SysRole>(SysRole.class);
        util.exportExcel(response, list, "角色数据");
    }

    /**
     * 根据角色编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @GetMapping(value = "/{roleId}")
    public R<SysRoleDetailVo> getInfo(@PathVariable String roleId) {
        return R.ok(roleService.detail(roleId));
    }

    /**
     * 新增角色
     */
    @PreAuthorize("@ss.hasPermi('system:role:add')")
    @Log(title = "角色管理", businessType = BusinessType.INSERT)
    @PostMapping
    public R<Void> add(@Valid @RequestBody SysRoleCreateDto sysRoleCreateDto) {
        return toResult(roleService.insertRole(SysRoleConverter.sysRoleCreateDtoToSysRole(sysRoleCreateDto)));
    }

    /**
     * 修改保存角色
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> edit(@Valid @RequestBody SysRoleEditDto sysRoleEditDto) {
        SysRole role = SysRoleConverter.sysRoleEditDtoToSysRole(sysRoleEditDto);
        roleService.updateRole(role);
        tokenService.refreshPermissionByRoleId(role.getRoleId(), permissionService);
        return R.ok();
    }

    /**
     * 修改保存数据权限
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PutMapping("/dataScope")
    public R<Void> dataScope(@Valid @RequestBody SysRoleScopeDto sysRoleScopeDto) {
        return toResult(roleService.authDataScope(SysRoleConverter.sysRoleScopeDtoToSysRole(sysRoleScopeDto)));
    }

    /**
     * 状态修改
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public R<Void> changeStatus(@Valid @RequestBody SysRoleStatusDto sysRoleStatusDto) {
        return toResult(roleService.updateRoleStatus(SysRoleConverter.sysRoleStatusDtoToSysRole(sysRoleStatusDto)));
    }

    /**
     * 删除角色
     */
    @PreAuthorize("@ss.hasPermi('system:role:remove')")
    @Log(title = "角色管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{roleIds}")
    public R<Void> remove(@PathVariable String[] roleIds) {
        return toResult(roleService.deleteRoleByIds(roleIds));
    }

    /**
     * 获取角色选择框列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @GetMapping("/optionselect")
    public R<List<SysRoleOptionVo>> optionselect() {
        return R.ok(roleService.selectRoleAll().stream()
                .map(SysRoleConverter::sysRoleToSysRoleOptionVo).toList());
    }

    /**
     * 查询已分配用户角色列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @GetMapping("/authUser/allocatedList")
    public TableDataInfo<SysRoleAllocatedUserListVo> allocatedList(SysRoleAllocatedUserListDto sysRoleAllocatedUserListDto) {
        SysUser user = SysUserConverter.sysRoleAllocatedUserListDtoToSysUser(sysRoleAllocatedUserListDto);
        startPage();
        return getDataTable(userService.selectAllocatedList(user), SysUserConverter::sysUserToSysRoleAllocatedUserListVo);
    }

    /**
     * 查询未分配用户角色列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @GetMapping("/authUser/unallocatedList")
    public TableDataInfo<SysRoleUnallocatedUserListVo> unallocatedList(SysRoleUnallocatedUserListDto sysRoleUnallocatedUserListDto) {
        SysUser user = SysUserConverter.sysRoleUnallocatedUserListDtoToSysUser(sysRoleUnallocatedUserListDto);
        startPage();
        return getDataTable(userService.selectUnallocatedList(user), SysUserConverter::sysUserToSysRoleUnallocatedUserListVo);
    }

    /**
     * 取消授权用户
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PutMapping("/authUser/cancel")
    public R<Void> cancelAuthUser(@Valid @RequestBody SysRoleCancelUserDto sysRoleCancelUserDto) {
        return toResult(roleService.deleteAuthUser(
                SysUserRoleConverter.sysRoleCancelUserDtoToSysUserRole(sysRoleCancelUserDto)));
    }

    /**
     * 批量取消授权用户
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PutMapping("/authUser/cancelAll")
    public R<Void> cancelAuthUserAll(@Valid SysRoleCancelUsersDto sysRoleCancelUsersDto) {
        return toResult(roleService.deleteAuthUsers(sysRoleCancelUsersDto.getRoleId(), sysRoleCancelUsersDto.getUserIds()));
    }

    /**
     * 批量选择用户授权
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PutMapping("/authUser/selectAll")
    public R<Void> selectAuthUserAll(@Valid SysRoleSelectUsersDto sysRoleSelectUsersDto) {
        return toResult(roleService.insertAuthUsers(sysRoleSelectUsersDto.getRoleId(), sysRoleSelectUsersDto.getUserIds()));
    }

    /**
     * 获取对应角色部门树列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @GetMapping(value = "/deptTree/{roleId}")
    public R<SysRoleDeptTreeVo> deptTree(@PathVariable String roleId) {
        return R.ok(deptService.roleTree(roleId));
    }
}
