package com.ruoyi.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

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
public class SysUserOnline extends BaseEntity
{
    @com.fasterxml.jackson.annotation.JsonIgnore
    private byte[] sessionData;

    private Integer expireTime;

    private LocalDateTime lastAccessTime;

    private LocalDateTime startTimestamp;

    private String status;

    private String loginName;

    @TableId(value = "sessionId", type = IdType.INPUT)
    private String sessionid;

    /** 会话编号 */
    @TableField(exist = false)
    private String tokenId;

    /** 部门名称 */
    private String deptName;

    /** 用户名称 */
    @TableField(exist = false)
    private String userName;

    /** 登录IP地址 */
    private String ipaddr;

    /** 登录地址 */
    private String loginLocation;

    /** 浏览器类型 */
    private String browser;

    /** 操作系统 */
    private String os;

    /** 登录时间 */
    @TableField(exist = false)
    private Long loginTime;


}
