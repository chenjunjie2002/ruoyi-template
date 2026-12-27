package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.xss.Xss;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;
import java.util.List;

/**
 * 用户信息表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_user`")
public class SysUser extends BaseEntity {
    /**
     * 用户ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "用户ID最大长度要小于 32")
    private String id;

    /**
     * 部门ID，关联 sys_dept.id
     */
    @TableField(value = "`sys_dept_id`")
    @Size(max = 32, message = "部门ID，关联 sys_dept.id最大长度要小于 32")
    private String sysDeptId;

    /**
     * 用户账号
     */
    @TableField(value = "`user_name`")
    @Size(max = 30, message = "用户账号最大长度要小于 30")
    @NotBlank(message = "用户账号不能为空")
    @Xss(message = "用户账号不能包含脚本字符")
    private String userName;

    /**
     * 用户昵称
     */
    @TableField(value = "`nick_name`")
    @Size(max = 30, message = "用户昵称最大长度要小于 30")
    @NotBlank(message = "用户昵称不能为空")
    @Xss(message = "用户昵称不能包含脚本字符")
    private String nickName;

    /**
     * 用户类型
     *
     * @see com.ruoyi.common.enums.UserType
     */
    @TableField(value = "`user_type`")
    @Size(max = 2, message = "用户类型（00系统用户）最大长度要小于 2")
    private String userType;

    /**
     * 用户邮箱
     */
    @TableField(value = "`email`")
    @Size(max = 50, message = "用户邮箱最大长度要小于 50")
    @Email(message = "邮箱格式不正确")
    private String email;

    /**
     * 手机号码
     */
    @TableField(value = "`phonenumber`")
    @Size(max = 11, message = "手机号码最大长度要小于 11")
    private String phonenumber;

    /**
     * 用户性别
     *
     * @see com.ruoyi.common.enums.UserSex
     */
    @TableField(value = "`sex`")
    @Size(max = 1, message = "用户性别（0男 1女 2未知）最大长度要小于 1")
    private String sex;

    /**
     * 头像地址
     */
    @TableField(value = "`avatar`")
    @Size(max = 512, message = "头像地址最大长度要小于 512")
    private String avatar;

    /** 用于认证的密码摘要，禁止序列化输出 */
    @TableField(value = "`password`")
    @Size(max = 100, message = "密码最大长度要小于 100")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @lombok.ToString.Exclude
    private String password;

    /**
     * 账号状态
     *
     * @see com.ruoyi.common.enums.UserStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "账号状态（0正常 1停用）最大长度要小于 1")
    private String status;

    /**
     * 最后登录IP
     */
    @TableField(value = "`login_ip`")
    @Size(max = 128, message = "最后登录IP最大长度要小于 128")
    private String loginIp;

    /**
     * 最后登录时间
     */
    @TableField(value = "`login_date`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date loginDate;

    /**
     * 密码最后更新时间
     */
    @TableField(value = "`pwd_update_date`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pwdUpdateDate;

    /** 所属部门信息 */
    @TableField(exist = false)
    private SysDept dept;

    /** 用户关联的角色列表 */
    @TableField(exist = false)
    private List<SysRole> roles;

    /** 角色编号列表 */
    @TableField(exist = false)
    private String[] roleIds;

    /** 岗位编号列表 */
    @TableField(exist = false)
    private String[] postIds;

    /**
     * 仅指定用户编号，供按主键查询或更新时使用。
     *
     * @param id 用户编号
     */
    public SysUser(String id) {
        this.id = id;
    }

    /**
     * 判断当前用户是否为内置管理员。
     *
     * @return 用户编号为管理员编号时返回 true
     */
    public boolean isAdmin() {
        return SecurityUtils.isAdmin(id);
    }

    /** 用户编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 部门编号对应的数据库列名 */
    public static final String COL_SYS_DEPT_ID = "sys_dept_id";
    /** 用户账号对应的数据库列名 */
    public static final String COL_USER_NAME = "user_name";
    /** 用户昵称对应的数据库列名 */
    public static final String COL_NICK_NAME = "nick_name";
    /** 用户类型对应的数据库列名 */
    public static final String COL_USER_TYPE = "user_type";
    /** 用户邮箱对应的数据库列名 */
    public static final String COL_EMAIL = "email";
    /** 手机号码对应的数据库列名 */
    public static final String COL_PHONENUMBER = "phonenumber";
    /** 用户性别对应的数据库列名 */
    public static final String COL_SEX = "sex";
    /** 头像地址对应的数据库列名 */
    public static final String COL_AVATAR = "avatar";
    /** 密码对应的数据库列名 */
    public static final String COL_PASSWORD = "password";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 最后登录IP对应的数据库列名 */
    public static final String COL_LOGIN_IP = "login_ip";
    /** 最后登录时间对应的数据库列名 */
    public static final String COL_LOGIN_DATE = "login_date";
    /** 密码最后更新时间对应的数据库列名 */
    public static final String COL_PWD_UPDATE_DATE = "pwd_update_date";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
}