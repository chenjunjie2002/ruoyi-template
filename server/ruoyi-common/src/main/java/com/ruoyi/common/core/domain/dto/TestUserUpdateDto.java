package com.ruoyi.common.core.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改演示用户的请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class TestUserUpdateDto {
    /** 演示用户的整数编号 */
    @NotNull(message = "用户ID不能为空")
    private Integer userId;
    /** 演示用户名 */
    private String username;
    /** 手机号码 */
    private String mobile;
}
