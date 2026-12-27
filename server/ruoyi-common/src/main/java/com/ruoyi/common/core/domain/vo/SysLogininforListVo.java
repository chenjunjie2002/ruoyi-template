package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/** 登录日志列表中的一条记录。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysLogininforListVo {
    /** 登录日志编号 */
    private String infoId;
    /** 用户登录账号 */
    private String userName;
    /**
     * 登录结果
     *
     * @see com.ruoyi.common.enums.LoginStatus
     */
    private String status;
    /** 登录 IP 地址 */
    private String ipaddr;
    /** 登录地点 */
    private String loginLocation;
    /** 浏览器名称及版本 */
    private String browser;
    /** 客户端操作系统 */
    private String os;
    /** 登录结果提示 */
    private String msg;
    /** 登录时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date loginTime;
}
