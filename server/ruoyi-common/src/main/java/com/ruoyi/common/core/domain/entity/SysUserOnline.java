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

import java.time.LocalDateTime;

/**
 * 在线用户记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_user_online`")
public class SysUserOnline extends BaseEntity {
    /**
     * 用户会话id
     */
    @TableId(value = "id", type = IdType.INPUT)
    @Size(max = 50, message = "用户会话id最大长度要小于 50")
    private String id;

    /**
     * 登录账号
     */
    @TableField(value = "`login_name`")
    @Size(max = 50, message = "登录账号最大长度要小于 50")
    private String loginName;

    /**
     * 部门名称
     */
    @TableField(value = "`dept_name`")
    @Size(max = 50, message = "部门名称最大长度要小于 50")
    private String deptName;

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
     * 会话在线状态
     *
     * @see com.ruoyi.common.enums.OnlineStatus
     */
    @TableField(value = "`status`")
    @Size(max = 10, message = "在线状态on_line在线off_line离线最大长度要小于 10")
    private String status;

    /**
     * session创建时间
     */
    @TableField(value = "`start_timestamp`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTimestamp;

    /**
     * session最后访问时间
     */
    @TableField(value = "`last_access_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastAccessTime;

    /**
     * 超时时间，单位为分钟
     */
    @TableField(value = "`expire_time`")
    private Integer expireTime;

    /**
     * 序列化的Session数据，用于服务重启后恢复会话
     */
    @TableField(value = "`session_data`")
    private byte[] sessionData;

    /** 在线会话编号，强制退出时使用 */
    @TableField(exist = false)
    private String tokenId;

    /** 用户登录账号 */
    @TableField(exist = false)
    private String userName;

    /** 会话登录或续期时间，Unix 毫秒时间戳 */
    @TableField(exist = false)
    private Long loginTime;

    /** 用户会话编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 登录账号对应的数据库列名 */
    public static final String COL_LOGIN_NAME = "login_name";
    /** 部门名称对应的数据库列名 */
    public static final String COL_DEPT_NAME = "dept_name";
    /** 登录IP地址对应的数据库列名 */
    public static final String COL_IPADDR = "ipaddr";
    /** 登录地点对应的数据库列名 */
    public static final String COL_LOGIN_LOCATION = "login_location";
    /** 浏览器类型对应的数据库列名 */
    public static final String COL_BROWSER = "browser";
    /** 操作系统对应的数据库列名 */
    public static final String COL_OS = "os";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** session创建时间对应的数据库列名 */
    public static final String COL_START_TIMESTAMP = "start_timestamp";
    /** session最后访问时间对应的数据库列名 */
    public static final String COL_LAST_ACCESS_TIME = "last_access_time";
    /** 超时时间对应的数据库列名 */
    public static final String COL_EXPIRE_TIME = "expire_time";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 序列化的Session数据对应的数据库列名 */
    public static final String COL_SESSION_DATA = "session_data";
}