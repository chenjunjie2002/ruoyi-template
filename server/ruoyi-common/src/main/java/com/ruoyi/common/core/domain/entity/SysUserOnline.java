package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.time.LocalDateTime;

/**
 * 当前在线会话
 *
 * @author ruoyi
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_user_online`", excludeProperty = {"createBy", "createTime", "updateBy", "updateTime", "remark", "delFlag"})
public class SysUserOnline extends BaseEntity {
    @com.fasterxml.jackson.annotation.JsonIgnore
    @TableField(value = "`session_data`")
    private byte[] sessionData;

    @TableField(value = "`expire_time`")
    private Integer expireTime;

    @TableField(value = "`last_access_time`")
    private LocalDateTime lastAccessTime;

    @TableField(value = "`start_timestamp`")
    private LocalDateTime startTimestamp;

    @TableField(value = "`status`")
    private String status;

    @TableField(value = "`login_name`")
    private String loginName;

    @TableId(value = "sessionId", type = IdType.INPUT)
    private String sessionid;

    /**
     * 会话编号
     */
    @TableField(exist = false)
    private String tokenId;

    /**
     * 部门名称
     */
    @TableField(value = "`dept_name`")
    private String deptName;

    /**
     * 用户名称
     */
    @TableField(exist = false)
    private String userName;

    /**
     * 登录IP地址
     */
    @TableField(value = "`ipaddr`")
    private String ipaddr;

    /**
     * 登录地址
     */
    @TableField(value = "`login_location`")
    private String loginLocation;

    /**
     * 浏览器类型
     */
    @TableField(value = "`browser`")
    private String browser;

    /**
     * 操作系统
     */
    @TableField(value = "`os`")
    private String os;

    /**
     * 登录时间
     */
    @TableField(exist = false)
    private Long loginTime;

    public static final String COL_SESSIONID = "sessionId";
    public static final String COL_LOGIN_NAME = "login_name";
    public static final String COL_DEPT_NAME = "dept_name";
    public static final String COL_IPADDR = "ipaddr";
    public static final String COL_LOGIN_LOCATION = "login_location";
    public static final String COL_BROWSER = "browser";
    public static final String COL_OS = "os";
    public static final String COL_STATUS = "status";
    public static final String COL_START_TIMESTAMP = "start_timestamp";
    public static final String COL_LAST_ACCESS_TIME = "last_access_time";
    public static final String COL_EXPIRE_TIME = "expire_time";
    public static final String COL_SESSION_DATA = "session_data";
}
