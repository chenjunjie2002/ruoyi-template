package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.annotation.Excel.ColumnType;
import com.ruoyi.common.core.domain.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.io.Serial;
import java.util.Date;

/**
 * 系统访问记录表 sys_logininfor
 *
 * @author ruoyi
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_logininfor`", excludeProperty = {"createBy", "createTime", "updateBy", "updateTime", "remark", "delFlag"})
public class SysLogininfor extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @Excel(name = "序号", cellType = ColumnType.NUMERIC)
    @TableId(value = "info_id", type = IdType.AUTO)
    private Long infoId;

    /**
     * 用户账号
     */
    @Excel(name = "用户账号")
    @TableField(value = "`user_name`")
    private String userName;

    /**
     * 登录状态 0成功 1失败
     */
    @Excel(name = "登录状态", readConverterExp = "0=成功,1=失败")
    @TableField(value = "`status`")
    private String status;

    /**
     * 登录IP地址
     */
    @Excel(name = "登录地址")
    @TableField(value = "`ipaddr`")
    private String ipaddr;

    /**
     * 登录地点
     */
    @Excel(name = "登录地点")
    @TableField(value = "`login_location`")
    private String loginLocation;

    /**
     * 浏览器类型
     */
    @Excel(name = "浏览器")
    @TableField(value = "`browser`")
    private String browser;

    /**
     * 操作系统
     */
    @Excel(name = "操作系统")
    @TableField(value = "`os`")
    private String os;

    /**
     * 提示消息
     */
    @Excel(name = "提示消息")
    @TableField(value = "`msg`")
    private String msg;

    /**
     * 访问时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "访问时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "`login_time`")
    private Date loginTime;

    public static final String COL_INFO_ID = "info_id";
    public static final String COL_USER_NAME = "user_name";
    public static final String COL_IPADDR = "ipaddr";
    public static final String COL_LOGIN_LOCATION = "login_location";
    public static final String COL_BROWSER = "browser";
    public static final String COL_OS = "os";
    public static final String COL_STATUS = "status";
    public static final String COL_MSG = "msg";
    public static final String COL_LOGIN_TIME = "login_time";
}
