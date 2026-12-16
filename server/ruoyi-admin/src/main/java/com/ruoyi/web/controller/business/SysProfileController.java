package com.ruoyi.web.controller.business;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSErrorCode;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.ObjectMetadata;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.R;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.framework.config.ServerConfig;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.domain.converter.SysUserConverter;
import com.ruoyi.system.domain.dto.UpdateAvatarDto;
import com.ruoyi.system.domain.dto.UpdateUserProfileDto;
import com.ruoyi.system.domain.vo.UpdateAvatarVo;
import com.ruoyi.system.service.ISysUserService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人信息 业务处理
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/user/profile")
public class SysProfileController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private TokenService tokenService;

    @Lazy
    @Autowired
    private OSS ossClient;

    @Autowired
    private ServerConfig serverConfig;

    /**
     * 个人信息
     */
    @GetMapping
    public AjaxResult profile()
    {
        LoginUser loginUser = getLoginUser();
        SysUser user = loginUser.getUser();
        AjaxResult ajax = AjaxResult.success(user);
        ajax.put("roleGroup", userService.selectUserRoleGroup(loginUser.getUsername()));
        ajax.put("postGroup", userService.selectUserPostGroup(loginUser.getUsername()));
        return ajax;
    }

    /**
     * 修改用户
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public R<Void> updateProfile(@Valid @RequestBody UpdateUserProfileDto updateUserProfileDto)
    {
        LoginUser loginUser = getLoginUser();
        // 基本资料不携带头像，避免其他会话把旧地址写回。
        SysUser currentUser = SysUserConverter.updateUserProfileDtoToSysUser(updateUserProfileDto);
        currentUser.setUserId(loginUser.getUserId());
        if (!userService.checkPhoneUnique(currentUser))
        {
            throw new ServiceException("修改用户'" + loginUser.getUsername() + "'失败，手机号码已存在");
        }
        if (!userService.checkEmailUnique(currentUser))
        {
            throw new ServiceException("修改用户'" + loginUser.getUsername() + "'失败，邮箱账号已存在");
        }
        if (userService.updateUserProfile(currentUser) <= 0)
        {
            throw new ServiceException("修改个人信息异常，请联系管理员");
        }
        SysUser cachedUser = loginUser.getUser();
        cachedUser.setNickName(currentUser.getNickName());
        cachedUser.setEmail(currentUser.getEmail());
        cachedUser.setPhonenumber(currentUser.getPhonenumber());
        if (StringUtils.isNotEmpty(currentUser.getSex()))
        {
            cachedUser.setSex(currentUser.getSex());
        }
        tokenService.setLoginUser(loginUser);
        return R.ok();
    }

    /**
     * 重置密码
     */
    @Log(title = "个人信息", businessType = BusinessType.UPDATE)
    @PutMapping("/updatePwd")
    public AjaxResult updatePwd(@RequestBody Map<String, String> params)
    {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        LoginUser loginUser = getLoginUser();
        Long userId = loginUser.getUserId();
        SysUser user = userService.selectUserById(userId);
        String password = user.getPassword();
        if (!SecurityUtils.matchesPassword(oldPassword, password))
        {
            return error("修改密码失败，旧密码错误");
        }
        if (SecurityUtils.matchesPassword(newPassword, password))
        {
            return error("新密码不能与旧密码相同");
        }
        newPassword = SecurityUtils.encryptPassword(newPassword);
        if (userService.resetUserPwd(userId, newPassword) > 0)
        {
            // 更新缓存用户密码&密码最后更新时间
            loginUser.getUser().setPwdUpdateDate(DateUtils.getNowDate());
            loginUser.getUser().setPassword(newPassword);
            tokenService.setLoginUser(loginUser);
            return success();
        }
        return error("修改密码异常，请联系管理员");
    }

    /**
     * 头像上传
     */
    @Log(title = "用户头像", businessType = BusinessType.UPDATE)
    @PostMapping("/avatar")
    public R<UpdateAvatarVo> avatar(@Valid @RequestBody UpdateAvatarDto updateAvatarDto)
    {
        LoginUser loginUser = getLoginUser();
        String prefix = Constants.OSS_AVATAR_PREFIX + loginUser.getUserId() + "/";
        String key = updateAvatarDto.getKey();
        if (!key.startsWith(prefix))
        {
            throw new ServiceException("头像地址不正确");
        }
        String host = serverConfig.getResourceHost();
        try
        {
            ObjectMetadata metadata = ossClient.getObjectMetadata(serverConfig.getBucket(), key);
            if (!MimeTypeUtils.IMAGE_PNG.equalsIgnoreCase(metadata.getContentType()))
            {
                throw new ServiceException("文件格式不正确");
            }
            if (metadata.getContentLength() < 1 || metadata.getContentLength() > Constants.OSS_MAX_BYTES)
            {
                throw new ServiceException("头像文件大小不正确");
            }
        }
        catch (OSSException | ClientException ex)
        {
            if (ex instanceof OSSException error && OSSErrorCode.NO_SUCH_KEY.equals(error.getErrorCode()))
            {
                throw new ServiceException("头像文件不存在");
            }
            ServiceException failure = new ServiceException("头像文件校验失败");
            failure.initCause(ex);
            throw failure;
        }
        String avatar = host + "/" + key;
        if (!userService.updateUserAvatar(loginUser.getUserId(), avatar))
        {
            throw new ServiceException("上传图片异常，请联系管理员");
        }
        loginUser.getUser().setAvatar(avatar);
        tokenService.setLoginUser(loginUser);
        return R.ok(new UpdateAvatarVo().setUrl(avatar));
    }
}
