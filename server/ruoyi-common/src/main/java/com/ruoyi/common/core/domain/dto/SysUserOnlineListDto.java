package com.ruoyi.common.core.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 在线会话筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysUserOnlineListDto extends BasePageDto {
    /** 会话编号关键字，支持部分匹配 */
    private String tokenId;
    /** 用户登录账号关键字 */
    private String userName;
    /** 部门名称关键字 */
    private String deptName;
    /** 登录 IP 地址关键字 */
    private String ipaddr;
    /** 登录地点 */
    private String loginLocation;
    /** 客户端操作系统 */
    private String os;
    /** 浏览器名称及版本 */
    private String browser;
    /** 登录起始时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date beginLoginTime;
    /** 登录截止时间（yyyy-MM-dd HH:mm:ss） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endLoginTime;
}
