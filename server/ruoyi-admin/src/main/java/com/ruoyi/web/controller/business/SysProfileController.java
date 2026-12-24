package com.ruoyi.web.controller.business;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.dto.UpdateAvatarDto;
import com.ruoyi.common.core.domain.dto.UpdatePasswordDto;
import com.ruoyi.common.core.domain.dto.UpdateUserProfileDto;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.vo.SysProfileVo;
import com.ruoyi.common.core.domain.vo.UpdateAvatarVo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.service.ISysUserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 个人信息 业务处理
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController {
    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    /**
     * 个人信息
     */
    @GetMapping
    public R<SysProfileVo> profile() {
        return R.ok(userService.currentProfile(getLoginUser()));
    }

    /**
     * 修改用户
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> updateProfile(@Valid @RequestBody UpdateUserProfileDto updateUserProfileDto) {
        LoginUser loginUser = getLoginUser();
        userService.updateCurrentProfile(loginUser, updateUserProfileDto);
        tokenService.setLoginUser(loginUser);
        return R.ok();
    }

    /**
     * 重置密码
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping("/updatePwd")
    public R<Void> updatePwd(@Valid @RequestBody UpdatePasswordDto updatePasswordDto) {
        LoginUser loginUser = getLoginUser();
        userService.updateCurrentPassword(loginUser, updatePasswordDto);
        tokenService.setLoginUser(loginUser);
        return R.ok();
    }

    /**
     * 头像上传
     */
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public R<UpdateAvatarVo> avatar(@Valid @RequestBody UpdateAvatarDto updateAvatarDto) {
        LoginUser loginUser = getLoginUser();
        UpdateAvatarVo result = userService.updateCurrentAvatar(loginUser, updateAvatarDto);
        tokenService.setLoginUser(loginUser);
        return R.ok(result);
    }
}
