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
    /**
     * 登录日志编号
     *
     * @required
     * @NotNull
     */
    private String infoId;
    /**
     * 用户登录账号
     *
     * @required
     * @Nullable
     */
    private String userName;
    /**
     * 登录结果
     *
     * @required
     * @Nullable
     * @see com.ruoyi.common.enums.LoginStatus
     */
    private String status;
    /**
     * 登录 IP 地址
     *
     * @required
     * @Nullable
     */
    private String ipaddr;
    /**
     * 登录地点
     *
     * @required
     * @Nullable
     */
    private String loginLocation;
    /**
     * 浏览器名称及版本
     *
     * @required
     * @Nullable
     */
    private String browser;
    /**
     * 客户端操作系统
     *
     * @required
     * @Nullable
     */
    private String os;
    /**
     * 登录结果提示
     *
     * @required
     * @Nullable
     */
    private String msg;
    /**
     * 登录时间
     *
     * @required
     * @Nullable
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date loginTime;
}
