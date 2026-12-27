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
 * 角色管理
 * 维护角色、菜单权限、数据范围及用户授权。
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

    /**
     * 分页查询角色
     * 在当前账号可见的范围内按角色名称、权限字符和状态等筛选。需要 system:role:list 权限。
     *
     * @param sysRoleListDto 角色筛选条件和分页参数
     * @return 角色列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @PostMapping("/list")
    public PageRes<SysRoleListVo> list(@Valid @RequestBody SysRoleListDto sysRoleListDto) {
        SysRoleQueryPojo role = SysRoleConverter.sysRoleListDtoToSysRoleQueryPojo(sysRoleListDto);
        return PageRes.from(roleService.selectRoleList(role, sysRoleListDto.toPage()), SysRoleConverter::sysRoleToSysRoleListVo);
    }

    /**
     * 导出角色
     * 沿用角色列表的筛选条件和数据范围，导出全部匹配记录。需要 system:role:export 权限。
     *
     * @param response 输出角色数据 Excel 文件
     * @param sysRoleExportDto 角色筛选条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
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
     * 获取角色详情
     * 读取可见角色的权限配置和版本，已选菜单通过角色菜单树获取。需要 system:role:query 权限。
     *
     * @param request 角色编号
     * @return 角色基本信息、数据范围和版本号
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/detail")
    public R<SysRoleDetailVo> getInfo(@Valid @RequestBody SysRoleDetailDto request) {
        return R.detail(roleService.detail(request.getRoleId()));
    }

    /**
     * 新增角色
     * 校验角色名称和权限字符的唯一性，并保存所选菜单。需要 system:role:add 权限。
     *
     * @param sysRoleCreateDto 角色资料和菜单编号列表
     * @return 角色创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:add')")
    @Log(title = "角色管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysRoleCreateDto sysRoleCreateDto) {
        return R.changed(roleService.insertRole(SysRoleConverter.sysRoleCreateDtoToSysRole(sysRoleCreateDto)));
    }

    /**
     * 修改角色
     * 按角色版本保存资料并替换菜单权限。需要 system:role:edit 权限。
     *
     * @param sysRoleEditDto 角色编号、版本号、角色资料和完整的菜单编号列表
     * @return 角色修改结果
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
     * 设置角色数据权限
     * 更新数据范围和部门树联动设置，并替换已关联部门。需要 system:role:edit 权限。
     *
     * @param sysRoleScopeDto 角色编号、版本号、数据范围及部门编号列表
     * @return 数据权限保存结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PostMapping("/dataScope")
    public R<Void> dataScope(@Valid @RequestBody SysRoleScopeDto sysRoleScopeDto) {
        return R.changed(roleService.authDataScope(SysRoleConverter.sysRoleScopeDtoToSysRole(sysRoleScopeDto)));
    }

    /**
     * 启用或停用角色
     * 按版本更新指定角色的状态。需要 system:role:edit 权限。
     *
     * @param sysRoleStatusDto 角色编号、目标状态和版本号
     * @return 角色状态更新结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.UPDATE)
    @PostMapping("/changeStatus")
    public R<Void> changeStatus(@Valid @RequestBody SysRoleStatusDto sysRoleStatusDto) {
        return R.changed(roleService.updateRoleStatus(SysRoleConverter.sysRoleStatusDtoToSysRole(sysRoleStatusDto)));
    }

    /**
     * 删除角色
     * 校验数据范围，已分配给用户的角色需先解除授权。需要 system:role:remove 权限。
     *
     * @param request 待删除的角色编号列表
     * @return 角色删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:remove')")
    @Log(title = "角色管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysRoleRemoveDto request) {
        return R.changed(roleService.deleteRoleByIds(request.getRoleIds()));
    }

    /**
     * 获取角色选项
     * 提供当前账号可见的角色供表单选择。需要 system:role:query 权限。
     *
     * @param request 空 JSON 对象 {}
     * @return 角色选项列表
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/optionselect")
    public R<List<SysRoleOptionVo>> optionselect(@RequestBody SysRoleOptionsDto request) {
        return R.ok(roleService.selectRoleAll().stream()
                .map(SysRoleConverter::sysRoleToSysRoleOptionVo).toList());
    }

    /**
     * 分页查询已授权用户
     * 查询当前数据范围内已经拥有指定角色的用户。需要 system:role:list 权限。
     *
     * @param sysRoleAllocatedUserListDto 角色编号、用户筛选条件和分页参数
     * @return 已授权用户及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @PostMapping("/authUser/allocatedList")
    public PageRes<SysRoleAllocatedUserListVo> allocatedList(@Valid @RequestBody SysRoleAllocatedUserListDto sysRoleAllocatedUserListDto) {
        SysUserQueryPojo user = SysUserConverter.sysRoleAllocatedUserListDtoToSysUserQueryPojo(sysRoleAllocatedUserListDto);
        return PageRes.from(userService.selectAllocatedList(user, sysRoleAllocatedUserListDto.toPage()), SysUserConverter::sysUserToSysRoleAllocatedUserListVo);
    }

    /**
     * 分页查询待授权用户
     * 查询当前数据范围内尚未拥有指定角色的用户。需要 system:role:list 权限。
     *
     * @param sysRoleUnallocatedUserListDto 角色编号、用户筛选条件和分页参数
     * @return 可选择的用户及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:role:list')")
    @PostMapping("/authUser/unallocatedList")
    public PageRes<SysRoleUnallocatedUserListVo> unallocatedList(@Valid @RequestBody SysRoleUnallocatedUserListDto sysRoleUnallocatedUserListDto) {
        SysUserQueryPojo user = SysUserConverter.sysRoleUnallocatedUserListDtoToSysUserQueryPojo(sysRoleUnallocatedUserListDto);
        return PageRes.from(userService.selectUnallocatedList(user, sysRoleUnallocatedUserListDto.toPage()), SysUserConverter::sysUserToSysRoleUnallocatedUserListVo);
    }

    /**
     * 取消单个用户的角色授权
     * 解除指定用户与角色之间的关联，保留用户的其他角色。需要 system:role:edit 权限。
     *
     * @param sysRoleCancelUserDto 角色编号和用户编号
     * @return 取消授权结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PostMapping("/authUser/cancel")
    public R<Void> cancelAuthUser(@Valid @RequestBody SysRoleCancelUserDto sysRoleCancelUserDto) {
        return R.changed(roleService.deleteAuthUser(
                SysUserRoleConverter.sysRoleCancelUserDtoToSysUserRole(sysRoleCancelUserDto)));
    }

    /**
     * 批量取消用户角色授权
     * 只解除提交的用户与指定角色之间的关联。需要 system:role:edit 权限。
     *
     * @param sysRoleCancelUsersDto 角色编号及待取消授权的用户编号列表
     * @return 批量取消授权结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PostMapping("/authUser/cancelAll")
    public R<Void> cancelAuthUserAll(@Valid @RequestBody SysRoleCancelUsersDto sysRoleCancelUsersDto) {
        return R.changed(roleService.deleteAuthUsers(sysRoleCancelUsersDto.getRoleId(), sysRoleCancelUsersDto.getUserIds()));
    }

    /**
     * 批量授权用户
     * 为选中的用户追加指定角色，保留已有的其他角色。需要 system:role:edit 权限。
     *
     * @param sysRoleSelectUsersDto 角色编号及待授权的用户编号列表
     * @return 批量授权结果
     */
    @PreAuthorize("@ss.hasPermi('system:role:edit')")
    @Log(title = "角色管理", businessType = BusinessType.GRANT)
    @PostMapping("/authUser/selectAll")
    public R<Void> selectAuthUserAll(@Valid @RequestBody SysRoleSelectUsersDto sysRoleSelectUsersDto) {
        return R.changed(roleService.insertAuthUsers(sysRoleSelectUsersDto.getRoleId(), sysRoleSelectUsersDto.getUserIds()));
    }

    /**
     * 查询角色数据权限部门树
     * 按角色加载部门选项，并回显已选部门。需要 system:role:query 权限。
     *
     * @param request 角色编号
     * @return 部门树和已选部门编号
     */
    @PreAuthorize("@ss.hasPermi('system:role:query')")
    @PostMapping("/deptTree")
    public R<SysRoleDeptTreeVo> deptTree(@Valid @RequestBody SysRoleDeptTreeDto request) {
        return R.ok(deptService.roleTree(request.getRoleId()));
    }
}
