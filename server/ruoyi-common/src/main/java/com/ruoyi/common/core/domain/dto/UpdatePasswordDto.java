package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改当前用户密码。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class UpdatePasswordDto {
    /** 当前登录密码 */
    @NotBlank(message = "旧密码不能为空")
    private String oldPassword;
    /** 新密码，不能与原密码相同 */
    @NotBlank(message = "新密码不能为空")
    private String newPassword;
}
