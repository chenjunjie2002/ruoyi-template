package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.converter.SysDeptConverter;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.SysUserAssignRoleDto;
import com.ruoyi.common.core.domain.dto.SysUserAuthRoleDto;
import com.ruoyi.common.core.domain.dto.SysUserCreateDto;
import com.ruoyi.common.core.domain.dto.SysUserDeptTreeDto;
import com.ruoyi.common.core.domain.dto.SysUserDetailDto;
import com.ruoyi.common.core.domain.dto.SysUserEditDto;
import com.ruoyi.common.core.domain.dto.SysUserExportDto;
import com.ruoyi.common.core.domain.dto.SysUserImportDto;
import com.ruoyi.common.core.domain.dto.SysUserImportTemplateDto;
import com.ruoyi.common.core.domain.dto.SysUserListDto;
import com.ruoyi.common.core.domain.dto.SysUserRemoveDto;
import com.ruoyi.common.core.domain.dto.SysUserResetPwdDto;
import com.ruoyi.common.core.domain.dto.SysUserStatusDto;
import com.ruoyi.common.core.domain.pojo.SysDeptQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysUserExportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserImportPojo;
import com.ruoyi.common.core.domain.pojo.SysUserQueryPojo;
import com.ruoyi.common.core.domain.vo.SysUserAuthRoleVo;
import com.ruoyi.common.core.domain.vo.SysUserDeptTreeVo;
import com.ruoyi.common.core.domain.vo.SysUserDetailVo;
import com.ruoyi.common.core.domain.vo.SysUserListVo;
import com.ruoyi.common.core.page.PageRes;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.service.ISysDeptService;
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
 * 用户信息
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user")
public class SysUserController {
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysDeptService deptService;

    /**
     * 获取用户列表
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @PostMapping("/list")
    public PageRes<SysUserListVo> list(@Valid @RequestBody SysUserListDto sysUserListDto) {
        SysUserQueryPojo user = SysUserConverter.sysUserListDtoToSysUserQueryPojo(sysUserListDto);
        return PageRes.from(userService.selectUserList(user, sysUserListDto.toPage()), SysUserConverter::sysUserToSysUserListVo);
    }

    @Log(title = "用户管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:user:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysUserExportDto sysUserExportDto) throws IOException {
        SysUserQueryPojo user = SysUserConverter.sysUserExportDtoToSysUserQueryPojo(sysUserExportDto);
        List<SysUserExportPojo> rows = userService.selectUserList(user).stream()
                .map(SysUserConverter::sysUserToSysUserExportPojo).toList();
        FileUtils.writeExcel(response, "用户数据", SysUserExportPojo.class, rows);
    }

    @Log(title = "用户管理", businessType = BusinessType.IMPORT)
    @PreAuthorize("@ss.hasPermi('system:user:import')")
    @PostMapping("/importData")
    public R<Void> importData(@Valid @RequestBody SysUserImportDto sysUserImportDto) throws IOException {
        return R.ok(null, userService.importData(sysUserImportDto));
    }

    @PostMapping("/importTemplate")
    public void importTemplate(@RequestBody SysUserImportTemplateDto request, HttpServletResponse response) throws IOException {
        FileUtils.writeExcel(response, "用户导入模板", SysUserImportPojo.class, List.of());
    }

    /**
     * 根据用户编号获取详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @PostMapping("/detail")
    public R<SysUserDetailVo> getInfo(@Valid @RequestBody SysUserDetailDto request) {
        return R.ok(userService.detail(request.getUserId()));
    }

    /**
     * 新增用户
     */
    @PreAuthorize("@ss.hasPermi('system:user:add')")
    @Log(title = "用户管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysUserCreateDto sysUserCreateDto) {
        return R.changed(userService.insertUser(SysUserConverter.sysUserCreateDtoToSysUser(sysUserCreateDto)));
    }

    /**
     * 修改用户
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysUserEditDto sysUserEditDto) {
        return R.changed(userService.updateUser(SysUserConverter.sysUserEditDtoToSysUser(sysUserEditDto)));
    }

    /**
     * 删除用户
     */
    @PreAuthorize("@ss.hasPermi('system:user:remove')")
    @Log(title = "用户管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysUserRemoveDto request) {
        return R.changed(userService.deleteUserByIds(request.getUserIds()));
    }

    /**
     * 重置密码
     */
    @PreAuthorize("@ss.hasPermi('system:user:resetPwd')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PostMapping("/resetPwd")
    public R<Void> resetPwd(@Valid @RequestBody SysUserResetPwdDto sysUserResetPwdDto) {
        return R.changed(userService.resetPwd(SysUserConverter.sysUserResetPwdDtoToSysUser(sysUserResetPwdDto)));
    }

    /**
     * 状态修改
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PostMapping("/changeStatus")
    public R<Void> changeStatus(@Valid @RequestBody SysUserStatusDto sysUserStatusDto) {
        return R.changed(userService.updateUserStatus(SysUserConverter.sysUserStatusDtoToSysUser(sysUserStatusDto)));
    }

    /**
     * 根据用户编号获取授权角色
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @PostMapping("/authRole")
    public R<SysUserAuthRoleVo> authRole(@Valid @RequestBody SysUserAuthRoleDto request) {
        return R.ok(userService.roleOptions(request.getUserId()));
    }

    /**
     * 用户授权角色
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.GRANT)
    @PostMapping("/assignRole")
    public R<Void> insertAuthRole(@Valid @RequestBody SysUserAssignRoleDto sysUserAssignRoleDto) {
        userService.insertUserAuth(sysUserAssignRoleDto.getUserId(), sysUserAssignRoleDto.getRoleIds(),
                sysUserAssignRoleDto.getVersion());
        return R.ok();
    }

    /**
     * 获取部门树列表
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @PostMapping("/deptTree")
    public R<List<SysUserDeptTreeVo>> deptTree(@Valid @RequestBody SysUserDeptTreeDto sysUserDeptTreeDto) {
        SysDeptQueryPojo dept = SysDeptConverter.sysUserDeptTreeDtoToSysDeptQueryPojo(sysUserDeptTreeDto);
        return R.ok(deptService.selectDeptTreeList(dept).stream()
                .map(SysDeptConverter::treeSelectToSysUserDeptTreeVo).toList());
    }
}
