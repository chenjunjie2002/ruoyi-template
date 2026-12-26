package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.xss.Xss;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class UpdateUserProfileDto {
    @NotNull(message = "个人资料缺少版本号")
    @PositiveOrZero
    private Integer version;

    @NotBlank(message = "用户昵称不能为空")
    @Xss(message = "用户昵称不能包含脚本字符")
    @Size(max = UserConstants.NICK_NAME_MAX_LENGTH, message = "用户昵称长度不能超过30个字符")
    private String nickName;

    @NotBlank(message = "手机号码不能为空")
    @Pattern(regexp = UserConstants.MOBILE_PATTERN, message = "请输入正确的手机号码")
    private String phonenumber;

    @NotBlank(message = "邮箱地址不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = UserConstants.EMAIL_MAX_LENGTH, message = "邮箱长度不能超过50个字符")
    private String email;

    @Pattern(regexp = UserConstants.SEX_PATTERN)
    private String sex;
}
