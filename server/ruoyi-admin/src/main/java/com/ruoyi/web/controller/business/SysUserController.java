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
 * 用户管理
 * 查询和维护用户、岗位与角色关系，支持 Excel 导入和导出。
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
     * 分页查询用户
     * 在当前账号的数据范围内筛选。deptId 包含下级部门，filterDeptId 只匹配指定部门。
     * 需要 system:user:list 权限。
     *
     * @param sysUserListDto 用户筛选条件和分页参数
     * @return 用户列表及分页信息
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @PostMapping("/list")
    public PageRes<SysUserListVo> list(@Valid @RequestBody SysUserListDto sysUserListDto) {
        SysUserQueryPojo user = SysUserConverter.sysUserListDtoToSysUserQueryPojo(sysUserListDto);
        return PageRes.from(userService.selectUserList(user, sysUserListDto.toPage()), SysUserConverter::sysUserToSysUserListVo);
    }

    /**
     * 导出用户
     * 使用用户列表的筛选条件，导出数据范围内的全部匹配记录。需要 system:user:export 权限。
     *
     * @param response 输出用户数据 Excel 文件
     * @param sysUserExportDto 用户筛选条件，无需分页
     * @throws IOException 生成或输出 Excel 文件失败
     */
    @Log(title = "用户管理", businessType = BusinessType.EXPORT)
    @PreAuthorize("@ss.hasPermi('system:user:export')")
    @PostMapping("/export")
    public void export(HttpServletResponse response, @Valid @RequestBody SysUserExportDto sysUserExportDto) throws IOException {
        SysUserQueryPojo user = SysUserConverter.sysUserExportDtoToSysUserQueryPojo(sysUserExportDto);
        List<SysUserExportPojo> rows = userService.selectUserList(user).stream()
                .map(SysUserConverter::sysUserToSysUserExportPojo).toList();
        FileUtils.writeExcel(response, "用户数据", SysUserExportPojo.class, rows);
    }

    /**
     * 导入用户
     * 按导入模板读取首个工作表。逐行保存，个别行失败时保留已成功的记录。需要 system:user:import 权限。
     *
     * @param sysUserImportDto Base64 编码的 Excel 文件和已有账号的更新选项
     * @return 导入结果，查看 msg 获取导入提示或失败原因
     * @throws IOException 读取导入文件失败
     */
    @Log(title = "用户管理", businessType = BusinessType.IMPORT)
    @PreAuthorize("@ss.hasPermi('system:user:import')")
    @PostMapping("/importData")
    public R<Void> importData(@Valid @RequestBody SysUserImportDto sysUserImportDto) throws IOException {
        return R.ok(null, userService.importData(sysUserImportDto));
    }

    /**
     * 下载用户导入模板
     * 获取与导入接口对应的 Excel 表头，填写后提交至 /system/user/importData。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @param response 输出用户导入模板 Excel 文件
     * @throws IOException 生成或输出 Excel 文件失败
     */
    @PostMapping("/importTemplate")
    public void importTemplate(@RequestBody SysUserImportTemplateDto request, HttpServletResponse response) throws IOException {
        FileUtils.writeExcel(response, "用户导入模板", SysUserImportPojo.class, List.of());
    }

    /**
     * 获取用户表单数据
     * 省略 userId 时只加载新增所需的选项，传入时同时返回用户及已选岗位和角色。需要 system:user:query 权限。
     *
     * @param request 可选的用户编号，新增时发送空对象
     * @return 岗位与角色选项，以及编辑时的用户资料和已选编号
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @PostMapping("/detail")
    public R<SysUserDetailVo> getInfo(@Valid @RequestBody SysUserDetailDto request) {
        return R.ok(userService.detail(request.getUserId()));
    }

    /**
     * 新增用户
     * 创建账号并保存角色、岗位关联。需要 system:user:add 权限。
     *
     * @param sysUserCreateDto 账号、初始密码、用户资料及关联编号
     * @return 用户创建结果
     */
    @PreAuthorize("@ss.hasPermi('system:user:add')")
    @Log(title = "用户管理", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    public R<Void> add(@Valid @RequestBody SysUserCreateDto sysUserCreateDto) {
        return R.changed(userService.insertUser(SysUserConverter.sysUserCreateDtoToSysUser(sysUserCreateDto)));
    }

    /**
     * 修改用户
     * 按用户版本保存资料并替换角色和岗位关联。密码和头像通过独立接口维护。需要 system:user:edit 权限。
     *
     * @param sysUserEditDto 用户编号、版本号、可编辑资料及完整的角色和岗位编号列表
     * @return 用户修改结果
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> edit(@Valid @RequestBody SysUserEditDto sysUserEditDto) {
        return R.changed(userService.updateUser(SysUserConverter.sysUserEditDtoToSysUser(sysUserEditDto)));
    }

    /**
     * 删除用户
     * 校验操作权限和数据范围后，移除用户及其角色、岗位关联。需要 system:user:remove 权限。
     *
     * @param request 待删除的用户编号列表
     * @return 用户删除结果
     */
    @PreAuthorize("@ss.hasPermi('system:user:remove')")
    @Log(title = "用户管理", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    public R<Void> remove(@Valid @RequestBody SysUserRemoveDto request) {
        return R.changed(userService.deleteUserByIds(request.getUserIds()));
    }

    /**
     * 重置用户密码
     * 管理员为指定用户设置新密码，无需提供原密码。需要 system:user:resetPwd 权限。
     *
     * @param sysUserResetPwdDto 目标用户编号和新密码
     * @return 密码重置结果
     */
    @PreAuthorize("@ss.hasPermi('system:user:resetPwd')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PostMapping("/resetPwd")
    public R<Void> resetPwd(@Valid @RequestBody SysUserResetPwdDto sysUserResetPwdDto) {
        return R.changed(userService.resetPwd(SysUserConverter.sysUserResetPwdDtoToSysUser(sysUserResetPwdDto)));
    }

    /**
     * 启用或停用用户
     * 按用户版本更新账号状态。需要 system:user:edit 权限。
     *
     * @param sysUserStatusDto 用户编号、目标状态和版本号
     * @return 账号状态更新结果
     */
    @PreAuthorize("@ss.hasPermi('system:user:edit')")
    @Log(title = "用户管理", businessType = BusinessType.UPDATE)
    @PostMapping("/changeStatus")
    public R<Void> changeStatus(@Valid @RequestBody SysUserStatusDto sysUserStatusDto) {
        return R.changed(userService.updateUserStatus(SysUserConverter.sysUserStatusDtoToSysUser(sysUserStatusDto)));
    }

    /**
     * 查询用户角色授权
     * 以角色的 flag 判断该用户是否已获授权。需要 system:user:query 权限。
     *
     * @param request 待授权的用户编号
     * @return 用户资料及带授权标记的角色列表
     */
    @PreAuthorize("@ss.hasPermi('system:user:query')")
    @PostMapping("/authRole")
    public R<SysUserAuthRoleVo> authRole(@Valid @RequestBody SysUserAuthRoleDto request) {
        return R.ok(userService.roleOptions(request.getUserId()));
    }

    /**
     * 分配用户角色
     * 按用户版本替换全部角色关联，提交空列表可清空授权。需要 system:user:edit 权限。
     *
     * @param sysUserAssignRoleDto 用户编号、用户版本号和完整的角色编号列表
     * @return 角色分配结果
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
     * 查询用户管理部门树
     * 在当前账号的数据范围内构建部门选择树。需要 system:user:list 权限。
     *
     * @param sysUserDeptTreeDto 部门筛选条件，无条件时发送空对象
     * @return 带禁用标记的部门树
     */
    @PreAuthorize("@ss.hasPermi('system:user:list')")
    @PostMapping("/deptTree")
    public R<List<SysUserDeptTreeVo>> deptTree(@Valid @RequestBody SysUserDeptTreeDto sysUserDeptTreeDto) {
        SysDeptQueryPojo dept = SysDeptConverter.sysUserDeptTreeDtoToSysDeptQueryPojo(sysUserDeptTreeDto);
        return R.ok(deptService.selectDeptTreeList(dept).stream()
                .map(SysDeptConverter::treeSelectToSysUserDeptTreeVo).toList());
    }
}
