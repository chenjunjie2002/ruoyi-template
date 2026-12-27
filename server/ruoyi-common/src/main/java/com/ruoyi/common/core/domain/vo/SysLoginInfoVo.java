package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Set;

/** 当前用户的身份、授权和密码提醒。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysLoginInfoVo {
    /** 当前登录用户的基本资料 */
    private UserVo user;
    /** 当前用户的角色权限字符集合 */
    private Set<String> roles;
    /** 当前账号的权限标识集合 */
    private Set<String> permissions;
    /**
     * 新密码的字符组成规则
     *
     * @see com.ruoyi.common.enums.PasswordRule
     */
    private String pwdChrtype;
    /** 是否提示修改初始密码 */
    private Boolean isDefaultModifyPwd;
    /** 是否已达到系统配置的密码有效期 */
    private Boolean isPasswordExpired;

    /** 用户基本资料。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class UserVo {
        /** 用户编号 */
        private String userId;
        /** 部门编号 */
        private String deptId;
        /** 用户登录账号 */
        private String userName;
        /** 用户昵称 */
        private String nickName;
        /**
         * 用户类型
         *
         * @see com.ruoyi.common.enums.UserType
         */
        private String userType;
        /** 邮箱地址 */
        private String email;
        /** 手机号码 */
        private String phonenumber;
        /**
         * 用户性别
         *
         * @see com.ruoyi.common.enums.UserSex
         */
        private String sex;
        /** 头像访问地址 */
        private String avatar;
        /**
         * 账号状态
         *
         * @see com.ruoyi.common.enums.UserStatus
         */
        private String status;
        /** 是否为内置管理员账号 */
        private boolean admin;
        /** 最近一次登录的 IP 地址 */
        private String loginIp;
        /** 最近一次登录时间 */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date loginDate;
        /** 最近一次修改密码的时间 */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date pwdUpdateDate;
        /** 创建人账号 */
        private String createBy;
        /** 创建时间 */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        /** 最后修改人账号 */
        private String updateBy;
        /** 最后修改时间 */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;
        /** 备注 */
        private String remark;
        /** 所属部门信息 */
        private DeptVo dept;
    }

    /** 用户所属部门。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class DeptVo {
        /** 部门编号 */
        private String deptId;
        /** 上级部门编号，根节点的上级为 0 */
        private String parentId;
        /** 从根到上级的部门编号，以逗号分隔 */
        private String ancestors;
        /** 部门名称 */
        private String deptName;
        /** 部门负责人 */
        private String leader;
        /** 显示顺序，值越小越靠前 */
        private Integer orderNum;
        /**
         * 部门状态
         *
         * @see com.ruoyi.common.enums.EnableStatus
         */
        private String status;
    }
}
