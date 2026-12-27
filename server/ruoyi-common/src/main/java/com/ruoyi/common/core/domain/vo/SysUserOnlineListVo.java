package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 一条在线会话，同一账号可对应多个会话。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysUserOnlineListVo {
    /** 在线会话编号，强制退出时使用 */
    private String tokenId;
    /** 部门名称 */
    private String deptName;
    /** 用户登录账号 */
    private String userName;
    /** 登录 IP 地址 */
    private String ipaddr;
    /** 登录地点 */
    private String loginLocation;
    /** 浏览器名称及版本 */
    private String browser;
    /** 客户端操作系统 */
    private String os;
    /** 会话登录或续期时间，Unix 毫秒时间戳 */
    private Long loginTime;
}
