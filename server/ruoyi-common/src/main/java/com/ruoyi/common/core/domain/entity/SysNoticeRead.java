package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.Date;

/**
 * 公告已读记录表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_notice_read`")
public class SysNoticeRead extends BaseEntity {
    /**
     * 已读主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "已读主键最大长度要小于 32")
    private String id;

    /**
     * 公告id，关联 sys_notice.id
     */
    @TableField(value = "`sys_notice_id`")
    @Size(max = 32, message = "公告id，关联 sys_notice.id最大长度要小于 32")
    @NotBlank(message = "公告id，关联 sys_notice.id不能为空")
    private String sysNoticeId;

    /**
     * 用户id，关联 sys_user.id
     */
    @TableField(value = "`sys_user_id`")
    @Size(max = 32, message = "用户id，关联 sys_user.id最大长度要小于 32")
    @NotBlank(message = "用户id，关联 sys_user.id不能为空")
    private String sysUserId;

    /**
     * 阅读时间
     */
    @TableField(value = "`read_time`")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotNull(message = "阅读时间不能为null")
    private Date readTime;

    public static final String COL_ID = "id";
    public static final String COL_SYS_NOTICE_ID = "sys_notice_id";
    public static final String COL_SYS_USER_ID = "sys_user_id";
    public static final String COL_READ_TIME = "read_time";
    public static final String COL_CREATE_TIME = "create_time";
    public static final String COL_UPDATE_TIME = "update_time";
    public static final String COL_CREATE_BY = "create_by";
    public static final String COL_UPDATE_BY = "update_by";
    public static final String COL_VERSION = "version";
    public static final String COL_DEL_FLAG = "del_flag";
    public static final String COL_REMARK = "remark";
}