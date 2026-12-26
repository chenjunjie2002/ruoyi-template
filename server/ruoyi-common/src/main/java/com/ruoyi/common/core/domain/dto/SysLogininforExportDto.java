package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 登录日志导出条件。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class SysLogininforExportDto {
    private String userName;
    private String ipaddr;
    private String status;
    private String beginTime;
    private String endTime;
    private String filterInfoId;
    private String filterLoginLocation;
    private String filterOs;
    private String filterBrowser;
    private String filterMsg;
    private String beginLoginTime;
    private String endLoginTime;
    private String orderByColumn;
    private String isAsc;
}
