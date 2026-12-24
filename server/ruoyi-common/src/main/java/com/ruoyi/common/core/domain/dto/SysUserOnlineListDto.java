package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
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
public class SysUserOnlineListDto {
    private String tokenId;
    private String userName;
    private String deptName;
    private String ipaddr;
    private String loginLocation;
    private String os;
    private String browser;
    private Date beginLoginTime;
    private Date endLoginTime;
}
