package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.SysProfileDetailDto;
import com.ruoyi.common.core.domain.dto.UpdateAvatarDto;
import com.ruoyi.common.core.domain.dto.UpdatePasswordDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.UpdateAvatarVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人资料
 * 维护当前登录用户的资料、密码和头像。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController {
    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    /**
     * 获取个人资料
     * 按当前会话读取账号资料及其关联的角色和岗位。需要登录。
     *
     * @param request 空 JSON 对象 {}
     * @return 个人资料、角色名称和岗位名称
     */
    @PostMapping("/detail")
    public R<SysProfileVo> profile(@RequestBody SysProfileDetailDto request) {
        return R.ok(userService.currentProfile(SecurityUtils.getLoginUser()));
    }

    /**
     * 修改个人资料
     * 按版本校验并保存资料，同步更新当前会话。需要登录。
     *
     * @param updateUserProfileDto 昵称、联系方式、性别和用户版本号
     * @return 资料修改结果
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    public R<Void> updateProfile(@Valid @RequestBody UpdateUserProfileDto updateUserProfileDto) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        userService.updateCurrentProfile(loginUser, updateUserProfileDto);
        tokenService.setLoginUser(loginUser);
        return R.ok();
    }

    /**
     * 修改本人密码
     * 校验原密码，新密码必须与原密码不同。需要登录。
     *
     * @param updatePasswordDto 原密码和新密码
     * @return 密码修改结果
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PostMapping("/updatePwd")
    public R<Void> updatePwd(@Valid @RequestBody UpdatePasswordDto updatePasswordDto) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        userService.updateCurrentPassword(loginUser, updatePasswordDto);
        tokenService.setLoginUser(loginUser);
        return R.ok();
    }

    /**
     * 更新个人头像
     * 先按 avatar 来源上传 PNG，再提交属于当前用户的对象键。需要登录。
     *
     * @param updateAvatarDto 上传成功后取得的头像对象键
     * @return 保存后的头像访问地址
     */
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public R<UpdateAvatarVo> avatar(@Valid @RequestBody UpdateAvatarDto updateAvatarDto) {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        UpdateAvatarVo result = userService.updateCurrentAvatar(loginUser, updateAvatarDto);
        tokenService.setLoginUser(loginUser);
        return R.ok(result);
    }
}
