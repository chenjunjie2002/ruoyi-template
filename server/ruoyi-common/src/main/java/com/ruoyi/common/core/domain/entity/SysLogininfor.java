package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/**
 * 系统访问记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_logininfor`", excludeProperty = BaseEntity.Fields.delFlag)
public class SysLogininfor extends BaseEntity {
    /**
     * 访问ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "访问ID最大长度要小于 32")
    private String id;

    /**
     * 用户账号
     */
    @TableField(value = "`user_name`")
    @Size(max = 50, message = "用户账号最大长度要小于 50")
    private String userName;

    /**
     * 登录IP地址
     */
    @TableField(value = "`ipaddr`")
    @Size(max = 128, message = "登录IP地址最大长度要小于 128")
    private String ipaddr;

    /**
     * 登录地点
     */
    @TableField(value = "`login_location`")
    @Size(max = 255, message = "登录地点最大长度要小于 255")
    private String loginLocation;

    /**
     * 浏览器类型
     */
    @TableField(value = "`browser`")
    @Size(max = 50, message = "浏览器类型最大长度要小于 50")
    private String browser;

    /**
     * 操作系统
     */
    @TableField(value = "`os`")
    @Size(max = 50, message = "操作系统最大长度要小于 50")
    private String os;

    /**
     * 登录状态（0成功 1失败）
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "登录状态（0成功 1失败）最大长度要小于 1")
    private String status;

    /**
     * 提示消息
     */
    @TableField(value = "`msg`")
    @Size(max = 255, message = "提示消息最大长度要小于 255")
    private String msg;

    /**
     * 访问时间
     */
    @TableField(value = "`login_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date loginTime;

    public static final String COL_ID = "id";
    public static final String COL_USER_NAME = "user_name";
    public static final String COL_IPADDR = "ipaddr";
    public static final String COL_LOGIN_LOCATION = "login_location";
    public static final String COL_BROWSER = "browser";
    public static final String COL_OS = "os";
    public static final String COL_STATUS = "status";
    public static final String COL_MSG = "msg";
    public static final String COL_LOGIN_TIME = "login_time";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_VERSION = "version";
    public static final String COL_REMARK = "remark";
}