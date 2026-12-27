package com.ruoyi.common.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/** 登录日志列表筛选条件。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
@EqualsAndHashCode(callSuper = true)
public class SysLogininforListDto extends BasePageDto {
    /** 用户登录账号关键字 */
    private String userName;
    /** 登录 IP 地址关键字 */
    private String ipaddr;
    /**
     * 登录结果
     *
     * @see com.ruoyi.common.enums.LoginStatus
     */
    private String status;
    /** 登录起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginTime;
    /** 登录截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endTime;
    /** 登录日志编号 */
    private String filterInfoId;
    /** 登录地点关键字 */
    private String filterLoginLocation;
    /** 客户端操作系统关键字 */
    private String filterOs;
    /** 浏览器名称及版本关键字 */
    private String filterBrowser;
    /** 登录结果提示关键字 */
    private String filterMsg;
    /** 登录起始时间（yyyy-MM-dd HH:mm:ss） */
    private String beginLoginTime;
    /** 登录截止时间（yyyy-MM-dd HH:mm:ss） */
    private String endLoginTime;
    /**
     * 排序字段，未指定有效排序时按登录时间降序
     *
     * @see com.ruoyi.common.enums.LoginLogSortField
     */
    private String orderByColumn;
    /**
     * 日志排序方向
     *
     * @see com.ruoyi.common.enums.LogSortDirection
     */
    private String isAsc;
}
