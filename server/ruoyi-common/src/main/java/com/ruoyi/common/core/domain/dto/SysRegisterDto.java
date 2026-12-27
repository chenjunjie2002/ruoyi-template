package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 用户注册。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRegisterDto {
    /** 登录账号（2 至 20 个字符） */
    private String username;
    /** 新账号的密码，长度为 5 至 20 个字符 */
    private String password;
    /** 验证码答案，开启图形验证码时必填 */
    private String code;
    /** 获取验证码时返回的标识，与答案成对提交 */
    private String uuid;
}
