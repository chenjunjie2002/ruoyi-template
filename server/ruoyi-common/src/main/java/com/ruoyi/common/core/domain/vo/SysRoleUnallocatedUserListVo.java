package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/** 未分配角色的用户列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysRoleUnallocatedUserListVo {
    /**
     * 用户编号
     *
     * @required
     * @NotNull
     */
    private String userId;
    /**
     * 部门编号
     *
     * @required
     * @Nullable
     */
    private String deptId;
    /**
     * 用户登录账号
     *
     * @required
     * @NotNull
     */
    private String userName;
    /**
     * 用户昵称
     *
     * @required
     * @NotNull
     */
    private String nickName;
    /**
     * 邮箱地址
     *
     * @required
     * @Nullable
     */
    private String email;
    /**
     * 手机号码
     *
     * @required
     * @Nullable
     */
    private String phonenumber;
    /**
     * 用户性别
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.UserSex
     */
    private String sex;
    /**
     * 头像访问地址
     *
     * @required
     * @Nullable
     */
    private String avatar;
    /**
     * 账号状态
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.UserStatus
     */
    private String status;
    /**
     * 是否为内置管理员账号
     *
     * @required
     * @NotNull
     */
    private boolean admin;
    /**
     * 创建时间
     *
     * @required
     * @NotNull
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
