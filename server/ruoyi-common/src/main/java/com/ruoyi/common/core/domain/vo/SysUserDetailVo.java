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

/** 新增和编辑用户的表单数据。未指定用户编号时只返回岗位和角色选项。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserDetailVo {
    /**
     * 编辑时返回的用户资料，新增时为 {@code null}
     *
     * @required
     * @Nullable
     */
    private UserVo user;
    /**
     * 岗位选项列表
     *
     * @required
     * @NotNull
     */
    private List<PostVo> posts;
    /**
     * 可选择的角色列表
     *
     * @required
     * @NotNull
     */
    private List<RoleVo> roles;
    /**
     * 用户已关联的岗位编号列表，新增时为 {@code null}
     *
     * @required
     * @Nullable
     */
    private List<String> postIds;
    /**
     * 用户已分配的角色编号列表，新增时为 {@code null}
     *
     * @required
     * @Nullable
     */
    private List<String> roleIds;

    /** 用户基本资料。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class UserVo {
        /**
         * 记录版本号，修改时原样提交
         *
         * @required
         * @NotNull
         */
        private Integer version;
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
         * 用户类型
         *
         * @required
         * @Nullable
         * @see com.ruoyi.common.enums.UserType
         */
        private String userType;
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
         * 最近一次登录的 IP 地址
         *
         * @required
         * @Nullable
         */
        private String loginIp;
        /**
         * 最近一次登录时间
         *
         * @required
         * @Nullable
         */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date loginDate;
        /**
         * 最近一次修改密码的时间
         *
         * @required
         * @Nullable
         */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private Date pwdUpdateDate;
        /**
         * 创建人账号
         *
         * @required
         * @NotNull
         */
        private String createBy;
        /**
         * 创建时间
         *
         * @required
         * @NotNull
         */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        /**
         * 最后修改人账号
         *
         * @required
         * @NotNull
         */
        private String updateBy;
        /**
         * 最后修改时间
         *
         * @required
         * @NotNull
         */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;
        /**
         * 备注
         *
         * @required
         * @Nullable
         */
        private String remark;
        /**
         * 所属部门信息
         *
         * @required
         * @Nullable
         */
        private DeptVo dept;
    }

    /** 用户所属部门。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class DeptVo {
        /**
         * 部门编号
         *
         * @required
         * @NotNull
         */
        private String deptId;
        /**
         * 上级部门编号，根节点的上级为 0
         *
         * @required
         * @Nullable
         */
        private String parentId;
        /**
         * 从根到上级的部门编号，以逗号分隔
         *
         * @required
         * @Nullable
         */
        private String ancestors;
        /**
         * 部门名称
         *
         * @required
         * @Nullable
         */
        private String deptName;
        /**
         * 部门负责人
         *
         * @required
         * @Nullable
         */
        private String leader;
        /**
         * 显示顺序，值越小越靠前
         *
         * @required
         * @Nullable
         */
        private Integer orderNum;
        /**
         * 部门状态
         *
         * @required
         * @Nullable
         * @see com.ruoyi.common.enums.EnableStatus
         */
        private String status;
    }

    /** 角色选项及授权状态。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class RoleVo {
        /**
         * 角色编号
         *
         * @required
         * @NotNull
         */
        private String roleId;
        /**
         * 角色名称
         *
         * @required
         * @NotNull
         */
        private String roleName;
        /**
         * 角色权限字符
         *
         * @required
         * @NotNull
         */
        private String roleKey;
        /**
         * 角色显示顺序，值越小越靠前
         *
         * @required
         * @NotNull
         */
        private Integer roleSort;
        /**
         * 角色数据范围
         *
         * @required
         * @Nullable
         * @see com.ruoyi.common.enums.DataScopeType
         */
        private String dataScope;
        /**
         * 菜单树勾选时是否联动父子节点
         *
         * @required
         * @NotNull
         */
        private boolean menuCheckStrictly;
        /**
         * 部门树勾选时是否联动父子节点
         *
         * @required
         * @NotNull
         */
        private boolean deptCheckStrictly;
        /**
         * 角色状态
         *
         * @required
         * @NotNull
         * @see com.ruoyi.common.enums.EnableStatus
         */
        private String status;
        /**
         * 是否为内置管理员角色
         *
         * @required
         * @NotNull
         */
        private boolean admin;
        /**
         * 角色选择标记，用户表单已选项以 roleIds 为准
         *
         * @required
         * @NotNull
         */
        private boolean flag;
        /**
         * 创建人账号
         *
         * @required
         * @NotNull
         */
        private String createBy;
        /**
         * 创建时间
         *
         * @required
         * @NotNull
         */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime createTime;
        /**
         * 最后修改人账号
         *
         * @required
         * @NotNull
         */
        private String updateBy;
        /**
         * 最后修改时间
         *
         * @required
         * @NotNull
         */
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime updateTime;
        /**
         * 备注
         *
         * @required
         * @Nullable
         */
        private String remark;
    }

    /** 岗位选项。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class PostVo {
        /**
         * 岗位编号
         *
         * @required
         * @NotNull
         */
        private String postId;
        /**
         * 岗位编码
         *
         * @required
         * @NotNull
         */
        private String postCode;
        /**
         * 岗位名称
         *
         * @required
         * @NotNull
         */
        private String postName;
        /**
         * 岗位显示顺序，值越小越靠前
         *
         * @required
         * @NotNull
         */
        private Integer postSort;
        /**
         * 岗位状态
         *
         * @required
         * @NotNull
         * @see com.ruoyi.common.enums.EnableStatus
         */
        private String status;
        /**
         * 岗位选择标记，用户表单已选项以 postIds 为准
         *
         * @required
         * @NotNull
         */
        private boolean flag;
    }
}
