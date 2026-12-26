package com.ruoyi.common.core.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/**
 * 在线会话筛选条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysUserOnlineListDto extends BasePageDto {
    private String tokenId;
    private String userName;
    private String deptName;
    private String ipaddr;
    private String loginLocation;
    private String os;
    private String browser;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date beginLoginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endLoginTime;
}
