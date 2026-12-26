package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserDetailVo {
    private UserVo user;
    private List<PostVo> posts;
    private List<RoleVo> roles;
    private List<String> postIds;
    private List<String> roleIds;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class UserVo {
        private Integer version;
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

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class RoleVo {
        private String roleId;
        private String roleName;
        private String roleKey;
        private Integer roleSort;
        private String dataScope;
        private boolean menuCheckStrictly;
        private boolean deptCheckStrictly;
        private String status;
        private boolean admin;
        private boolean flag;
        private String createBy;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        private String updateBy;
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;
        private String remark;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class PostVo {
        private String postId;
        private String postCode;
        private String postName;
        private Integer postSort;
        private String status;
        private boolean flag;
    }
}
