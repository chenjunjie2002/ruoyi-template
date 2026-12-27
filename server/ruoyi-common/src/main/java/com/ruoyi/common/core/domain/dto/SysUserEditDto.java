package com.ruoyi.common.core.domain.dto;

import com.ruoyi.common.xss.Xss;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 修改用户。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserEditDto {
    /** 读取记录时的版本号，用于并发修改校验 */
    @NotNull
    @PositiveOrZero
    private Integer version;
    /** 用户编号 */
    @NotBlank(message = "用户编号不能为空")
    private String userId;
    /** 用户所属部门编号 */
    private String deptId;
    /** 用户登录账号 */
    @Xss(message = "用户账号不能包含脚本字符")
    @NotBlank(message = "用户账号不能为空")
    @Size(min = 0, max = 30, message = "用户账号长度不能超过30个字符")
    private String userName;
    /** 用户昵称 */
    @Xss(message = "用户昵称不能包含脚本字符")
    @Size(min = 0, max = 30, message = "用户昵称长度不能超过30个字符")
    private String nickName;
    /** 邮箱地址 */
    @Email(message = "邮箱格式不正确")
    @Size(min = 0, max = 50, message = "邮箱长度不能超过50个字符")
    private String email;
    /** 手机号码 */
    @Size(min = 0, max = 11, message = "手机号码长度不能超过11个字符")
    private String phonenumber;
    /**
     * 用户性别
     *
     * @see com.ruoyi.common.enums.UserSex
     */
    private String sex;
    /**
     * 账号状态
     *
     * @see com.ruoyi.common.enums.UserStatus
     */
    private String status;
    /** 保存后的完整角色编号列表，空数组表示清空 */
    private String[] roleIds;
    /** 保存后的完整岗位编号列表，空数组表示清空 */
    private String[] postIds;
    /** 备注 */
    private String remark;
}
