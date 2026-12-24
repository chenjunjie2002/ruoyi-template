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

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysLoginInfoVo {
    private UserVo user;
    private Set<String> roles;
    private Set<String> permissions;
    private String pwdChrtype;
    private Boolean isDefaultModifyPwd;
    private Boolean isPasswordExpired;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class UserVo {
        private String userId;
        private String deptId;
        private String userName;
        private String nickName;
        private String userType;
        private String email;
        private String phonenumber;
        private String sex;
        private String avatar;
        private String status;
        private boolean admin;
        private String loginIp;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date loginDate;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date pwdUpdateDate;
        private String createBy;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        private String updateBy;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;
        private String remark;
        private DeptVo dept;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class DeptVo {
        private String deptId;
        private String parentId;
        private String ancestors;
        private String deptName;
        private String leader;
        private Integer orderNum;
        private String status;
    }
}
