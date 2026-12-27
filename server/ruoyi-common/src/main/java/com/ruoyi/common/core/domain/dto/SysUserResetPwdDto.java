package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 重置用户密码。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserResetPwdDto {
    /** 用户编号 */
    @NotBlank
    private String userId;
    /** 管理员为目标用户设置的新密码 */
    @NotBlank
    private String password;
}
