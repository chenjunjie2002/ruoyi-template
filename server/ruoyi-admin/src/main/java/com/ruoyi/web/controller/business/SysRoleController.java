package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysRoleConverter;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.converter.SysUserRoleConverter;
import com.ruoyi.common.core.domain.dto.SysRoleAllocatedUserListDto;
import com.ruoyi.common.core.domain.dto.SysRoleCancelUserDto;
import com.ruoyi.common.core.domain.dto.SysRoleCancelUsersDto;
import com.ruoyi.common.core.domain.dto.SysRoleCreateDto;
import com.ruoyi.common.core.domain.dto.SysRoleDeptTreeDto;
import com.ruoyi.common.core.domain.dto.SysRoleDetailDto;
import com.ruoyi.common.core.domain.dto.SysRoleEditDto;
import com.ruoyi.common.core.domain.dto.SysRoleExportDto;
import com.ruoyi.common.core.domain.dto.SysRoleListDto;
import com.ruoyi.common.core.domain.dto.SysRoleOptionsDto;
import com.ruoyi.common.core.domain.dto.SysRoleRemoveDto;
import com.ruoyi.common.core.domain.dto.SysRoleScopeDto;
import com.ruoyi.common.core.domain.dto.SysRoleSelectUsersDto;
import com.ruoyi.common.core.domain.dto.SysRoleStatusDto;
import com.ruoyi.common.core.domain.dto.SysRoleUnallocatedUserListDto;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.pojo.SysRoleExportPojo;
import com.ruoyi.common.core.domain.pojo.SysRoleQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.domain.vo.SysRoleAllocatedUserListVo;
import com.ruoyi.common.core.domain.vo.SysRoleDeptTreeVo;
import com.ruoyi.common.core.domain.vo.SysRoleDetailVo;
import com.ruoyi.common.core.domain.vo.SysRoleListVo;
import com.ruoyi.common.core.domain.vo.SysRoleOptionVo;
import com.ruoyi.common.core.domain.vo.SysRoleUnallocatedUserListVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

/**
 * 角色信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/role")
public class SysRoleController {
    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysDeptService deptService;

    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @PostMapping("/list")
    public PageRes<SysRoleListVo> list(@Valid @RequestBody SysRoleListDto sysRoleListDto) {
        SysRoleQueryPojo role = SysRoleConverter.sysRoleListDtoToSysRoleQueryPojo(sysRoleListDto);
        return PageRes.from(roleService.selectRoleList(role, sysRoleListDto.toPage()), SysRoleConverter::sysRoleToSysRoleListVo);
    }

    @Log(title = "角色管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:role:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysRoleExportDto sysRoleExportDto) throws IOException {
        SysRoleQueryPojo role = SysRoleConverter.sysRoleExportDtoToSysRoleQueryPojo(sysRoleExportDto);
        List<SysRoleExportPojo> rows = roleService.selectRoleList(role).stream()
                .map(SysRoleConverter::sysRoleToSysRoleExportPojo).toList();
        FileUtils.writeExcel(response, "角色数据", SysRoleExportPojo.class, rows);
    }

    /**
     * 根据角色编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/detail")
    public R<SysRoleDetailVo> getInfo(@Valid @RequestBody SysRoleDetailDto request) {
        return R.detail(roleService.detail(request.getRoleId()));
    }

    /**
     * 新增角色
     */
    @PreAuthorize("@ss.hasPermi('system:role:add')")
    @Log(title = "角色管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysRoleCreateDto sysRoleCreateDto) {
        return R.changed(roleService.insertRole(SysRoleConverter.sysRoleCreateDtoToSysRole(sysRoleCreateDto)));
    }

    /**
     * 修改保存角色
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysRoleEditDto sysRoleEditDto) {
        SysRole role = SysRoleConverter.sysRoleEditDtoToSysRole(sysRoleEditDto);
        roleService.updateRole(role);
        return R.ok();
    }

    /**
     * 修改保存数据权限
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PostMapping("/dataScope")
    public R<Void> dataScope(@Valid @RequestBody SysRoleScopeDto sysRoleScopeDto) {
        return R.changed(roleService.authDataScope(SysRoleConverter.sysRoleScopeDtoToSysRole(sysRoleScopeDto)));
    }

    /**
     * 状态修改
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PostMapping("/changeStatus")
    public R<Void> changeStatus(@Valid @RequestBody SysRoleStatusDto sysRoleStatusDto) {
        return R.changed(roleService.updateRoleStatus(SysRoleConverter.sysRoleStatusDtoToSysRole(sysRoleStatusDto)));
    }

    /**
     * 删除角色
     */
    @PreAuthorize("@ss.hasPermi('system:role:remove')")
    @Log(title = "角色管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysRoleRemoveDto request) {
        return R.changed(roleService.deleteRoleByIds(request.getRoleIds()));
    }

    /**
     * 获取角色选择框列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/optionselect")
    public R<List<SysRoleOptionVo>> optionselect(@RequestBody SysRoleOptionsDto request) {
        return R.ok(roleService.selectRoleAll().stream()
                .map(SysRoleConverter::sysRoleToSysRoleOptionVo).toList());
    }

    /**
     * 查询已分配用户角色列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @PostMapping("/authUser/allocatedList")
    public PageRes<SysRoleAllocatedUserListVo> allocatedList(@Valid @RequestBody SysRoleAllocatedUserListDto sysRoleAllocatedUserListDto) {
        SysUserQueryPojo user = SysUserConverter.sysRoleAllocatedUserListDtoToSysUserQueryPojo(sysRoleAllocatedUserListDto);
        return PageRes.from(userService.selectAllocatedList(user, sysRoleAllocatedUserListDto.toPage()), SysUserConverter::sysUserToSysRoleAllocatedUserListVo);
    }

    /**
     * 查询未分配用户角色列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @PostMapping("/authUser/unallocatedList")
    public PageRes<SysRoleUnallocatedUserListVo> unallocatedList(@Valid @RequestBody SysRoleUnallocatedUserListDto sysRoleUnallocatedUserListDto) {
        SysUserQueryPojo user = SysUserConverter.sysRoleUnallocatedUserListDtoToSysUserQueryPojo(sysRoleUnallocatedUserListDto);
        return PageRes.from(userService.selectUnallocatedList(user, sysRoleUnallocatedUserListDto.toPage()), SysUserConverter::sysUserToSysRoleUnallocatedUserListVo);
    }

    /**
     * 取消授权用户
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PostMapping("/authUser/cancel")
    public R<Void> cancelAuthUser(@Valid @RequestBody SysRoleCancelUserDto sysRoleCancelUserDto) {
        return R.changed(roleService.deleteAuthUser(
                SysUserRoleConverter.sysRoleCancelUserDtoToSysUserRole(sysRoleCancelUserDto)));
    }

    /**
     * 批量取消授权用户
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PostMapping("/authUser/cancelAll")
    public R<Void> cancelAuthUserAll(@Valid @RequestBody SysRoleCancelUsersDto sysRoleCancelUsersDto) {
        return R.changed(roleService.deleteAuthUsers(sysRoleCancelUsersDto.getRoleId(), sysRoleCancelUsersDto.getUserIds()));
    }

    /**
     * 批量选择用户授权
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PostMapping("/authUser/selectAll")
    public R<Void> selectAuthUserAll(@Valid @RequestBody SysRoleSelectUsersDto sysRoleSelectUsersDto) {
        return R.changed(roleService.insertAuthUsers(sysRoleSelectUsersDto.getRoleId(), sysRoleSelectUsersDto.getUserIds()));
    }

    /**
     * 获取对应角色部门树列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/deptTree")
    public R<SysRoleDeptTreeVo> deptTree(@Valid @RequestBody SysRoleDeptTreeDto request) {
        return R.ok(deptService.roleTree(request.getRoleId()));
    }
}
