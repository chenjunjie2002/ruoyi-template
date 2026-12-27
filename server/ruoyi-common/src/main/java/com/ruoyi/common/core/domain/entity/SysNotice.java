package com.ruoyi.common.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 通知公告表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
@TableName(value = "`sys_notice`")
public class SysNotice extends BaseEntity {
    /**
     * 公告ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @Size(max = 32, message = "公告ID最大长度要小于 32")
    private String id;

    /**
     * 公告标题
     */
    @TableField(value = "`notice_title`")
    @Size(max = 50, message = "公告标题最大长度要小于 50")
    @NotBlank(message = "公告标题不能为空")
    private String noticeTitle;

    /**
     * 公告类型
     *
     * @see com.ruoyi.common.enums.NoticeType
     */
    @TableField(value = "`notice_type`")
    @Size(max = 1, message = "公告类型（1通知 2公告）最大长度要小于 1")
    @NotBlank(message = "公告类型（1通知 2公告）不能为空")
    private String noticeType;

    /**
     * 公告状态
     *
     * @see com.ruoyi.common.enums.NoticeStatus
     */
    @TableField(value = "`status`")
    @Size(max = 1, message = "公告状态（0正常 1关闭）最大长度要小于 1")
    private String status;

    /**
     * 公告内容
     */
    @TableField(value = "`notice_content`")
    private String noticeContent;

    /** 当前用户是否已读 */
    @TableField(exist = false)
    private Boolean isRead;

    /** 公告编号对应的数据库列名 */
    public static final String COL_ID = "id";
    /** 公告标题对应的数据库列名 */
    public static final String COL_NOTICE_TITLE = "notice_title";
    /** 公告类型对应的数据库列名 */
    public static final String COL_NOTICE_TYPE = "notice_type";
    /** 状态对应的数据库列名 */
    public static final String COL_STATUS = "status";
    /** 创建人账号对应的数据库列名 */
    public static final String COL_CREATE_BY = "create_by";
    /** 创建时间对应的数据库列名 */
    public static final String COL_CREATE_TIME = "create_time";
    /** 最后修改人账号对应的数据库列名 */
    public static final String COL_UPDATE_BY = "update_by";
    /** 最后修改时间对应的数据库列名 */
    public static final String COL_UPDATE_TIME = "update_time";
    /** 备注对应的数据库列名 */
    public static final String COL_REMARK = "remark";
    /** 乐观锁版本号对应的数据库列名 */
    public static final String COL_VERSION = "version";
    /** 逻辑删除标记对应的数据库列名 */
    public static final String COL_DEL_FLAG = "del_flag";
    /** 公告内容对应的数据库列名 */
    public static final String COL_NOTICE_CONTENT = "notice_content";
}